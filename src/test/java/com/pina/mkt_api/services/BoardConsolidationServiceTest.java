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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe BoardConsolidationService")
class BoardConsolidationServiceTest {

    @Mock
    private BoardRepository boardRepository;
    @Mock
    private BoardColumnRepository columnRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private BoardConsolidationService consolidationService;

    private User user(Long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    private BoardColumn column(Long id, Board board, int position) {
        BoardColumn c = new BoardColumn();
        c.setId(id);
        c.setBoard(board);
        c.setPosition(position);
        return c;
    }

    private Tag tag(Long id, String name, Board board) {
        Tag t = new Tag();
        t.setId(id);
        t.setName(name);
        t.setBoard(board);
        return t;
    }

    @Test
    @DisplayName("Não faz nada quando nenhuma empresa tem mais de um board")
    void naoFazNadaSemDuplicados() {
        Mockito.when(boardRepository.findCompanyIdsWithMultipleBoards()).thenReturn(List.of());

        consolidationService.consolidateAll();

        Mockito.verify(boardRepository, Mockito.never()).delete(Mockito.any());
    }

    @Test
    @DisplayName("Junta colunas, membros e tags no board mais antigo e apaga o extra")
    void juntaNoBoardMaisAntigo() {
        Board principal = new Board();
        principal.setId(1L);
        principal.setUsers(new ArrayList<>(List.of(user(7L))));
        Board extra = new Board();
        extra.setId(2L);
        extra.setUsers(List.of(user(7L), user(8L)));

        BoardColumn colPrincipal = column(10L, principal, 0);
        BoardColumn colExtraB = column(21L, extra, 1);
        BoardColumn colExtraA = column(20L, extra, 0);

        Tag designPrincipal = tag(1L, "Design", principal);
        Tag designExtra = tag(2L, "design", extra);
        Tag campanha = tag(3L, "Campanha", extra);

        Card card = new Card();
        card.setId(100L);
        card.setTags(new ArrayList<>(List.of(designExtra, campanha)));

        Mockito.when(boardRepository.findCompanyIdsWithMultipleBoards()).thenReturn(List.of(5L));
        Mockito.when(boardRepository.findByCompanyIdOrderByIdAsc(5L)).thenReturn(List.of(principal, extra));
        Mockito.when(columnRepository.findByBoardId(1L)).thenReturn(List.of(colPrincipal));
        Mockito.when(columnRepository.findByBoardId(2L)).thenReturn(List.of(colExtraB, colExtraA));
        Mockito.when(tagRepository.findByBoardIdOrderByNameAsc(1L)).thenReturn(new ArrayList<>(List.of(designPrincipal)));
        Mockito.when(tagRepository.findByBoardIdOrderByNameAsc(2L)).thenReturn(List.of(campanha, designExtra));
        Mockito.when(cardRepository.findByTagId(2L)).thenReturn(List.of(card));

        consolidationService.consolidateAll();

        // Colunas do extra vão para depois das do principal, mantendo a ordem entre elas.
        Assertions.assertEquals(principal, colExtraA.getBoard());
        Assertions.assertEquals(1, colExtraA.getPosition());
        Assertions.assertEquals(2, colExtraB.getPosition());
        // Membros somados sem repetir.
        Assertions.assertEquals(List.of(7L, 8L), principal.getUsers().stream().map(User::getId).toList());
        // Tag sem par muda de board; tag com o mesmo nome é trocada pela do principal e apagada.
        Assertions.assertEquals(principal, campanha.getBoard());
        Assertions.assertTrue(card.getTags().contains(designPrincipal));
        Assertions.assertFalse(card.getTags().contains(designExtra));
        Mockito.verify(tagRepository).delete(designExtra);
        // O board extra é apagado sem levar as colunas e tags que foram movidas.
        Assertions.assertTrue(extra.getColumns().isEmpty());
        Mockito.verify(boardRepository).delete(extra);
    }
}
