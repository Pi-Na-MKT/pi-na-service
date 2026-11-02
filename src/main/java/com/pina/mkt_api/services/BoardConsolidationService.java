package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.repositories.BoardColumnRepository;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.CardRepository;
import com.pina.mkt_api.repositories.TagRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Migração única para a regra "uma empresa, um board": junta no board mais antigo
// (menor id) as colunas, os cards, os membros e as tags dos outros boards da empresa,
// e apaga os boards extras. Sem empresas com mais de um board, não faz nada.
@Service
public class BoardConsolidationService {

    private static final Logger log = LoggerFactory.getLogger(BoardConsolidationService.class);

    private final BoardRepository boardRepository;
    private final BoardColumnRepository columnRepository;
    private final TagRepository tagRepository;
    private final CardRepository cardRepository;

    public BoardConsolidationService(BoardRepository boardRepository, BoardColumnRepository columnRepository,
                                     TagRepository tagRepository, CardRepository cardRepository) {
        this.boardRepository = boardRepository;
        this.columnRepository = columnRepository;
        this.tagRepository = tagRepository;
        this.cardRepository = cardRepository;
    }

    @Transactional
    public void consolidateAll() {
        for (Long companyId : boardRepository.findCompanyIdsWithMultipleBoards()) {
            List<Board> boards = boardRepository.findByCompanyIdOrderByIdAsc(companyId);
            Board main = boards.get(0);
            for (Board extra : boards.subList(1, boards.size())) {
                merge(main, extra);
                log.info("Board id={} da empresa id={} foi juntado ao board id={}.", extra.getId(), companyId, main.getId());
            }
        }
    }

    private void merge(Board main, Board extra) {
        moveColumns(main, extra);
        mergeMembers(main, extra);
        mergeTags(main, extra);
        boardRepository.save(main);

        // As listas em memória ainda apontam para as colunas e tags que foram movidas.
        // Esvaziá-las evita que a exclusão em cascata do board apague esses itens.
        extra.setColumns(new ArrayList<>());
        extra.setTags(new ArrayList<>());
        boardRepository.delete(extra);
    }

    // As colunas do board extra entram depois das colunas do board principal, na mesma ordem.
    private void moveColumns(Board main, Board extra) {
        int nextPosition = columnRepository.findByBoardId(main.getId()).stream()
                .map(BoardColumn::getPosition).filter(Objects::nonNull)
                .max(Integer::compare).map(p -> p + 1).orElse(0);

        List<BoardColumn> columns = columnRepository.findByBoardId(extra.getId()).stream()
                .sorted(Comparator.comparing(BoardColumn::getPosition, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BoardColumn::getId))
                .toList();
        for (BoardColumn column : columns) {
            column.setBoard(main);
            column.setPosition(nextPosition++);
            columnRepository.save(column);
        }
    }

    private void mergeMembers(Board main, Board extra) {
        List<User> members = main.getUsers() != null ? new ArrayList<>(main.getUsers()) : new ArrayList<>();
        if (extra.getUsers() != null) {
            for (User user : extra.getUsers()) {
                boolean alreadyMember = members.stream().anyMatch(m -> m.getId().equals(user.getId()));
                if (!alreadyMember) members.add(user);
            }
        }
        main.setUsers(members);
    }

    // Tag com o mesmo nome (sem diferenciar maiúsculas) vira uma só: os cards passam a usar a do
    // board principal. As demais tags só mudam de board.
    private void mergeTags(Board main, Board extra) {
        List<Tag> mainTags = tagRepository.findByBoardIdOrderByNameAsc(main.getId());
        for (Tag tag : tagRepository.findByBoardIdOrderByNameAsc(extra.getId())) {
            Tag same = mainTags.stream()
                    .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(tag.getName()))
                    .findFirst().orElse(null);
            if (same == null) {
                tag.setBoard(main);
                tagRepository.save(tag);
                mainTags.add(tag);
                continue;
            }
            for (Card card : cardRepository.findByTagId(tag.getId())) {
                List<Tag> tags = new ArrayList<>(card.getTags());
                tags.removeIf(t -> t.getId().equals(tag.getId()));
                if (tags.stream().noneMatch(t -> t.getId().equals(same.getId()))) tags.add(same);
                card.setTags(tags);
                cardRepository.save(card);
            }
            tagRepository.delete(tag);
        }
    }
}
