package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.enums.TagColor;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.TagRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Tags pertencem a um board. Qualquer membro do board pode criar, editar e excluir.
@Service
public class TagService {

    private final TagRepository tagRepository;
    private final BoardRepository boardRepository;
    private final SecurityUtils securityUtils;

    public TagService(TagRepository tagRepository, BoardRepository boardRepository, SecurityUtils securityUtils) {
        this.tagRepository = tagRepository;
        this.boardRepository = boardRepository;
        this.securityUtils = securityUtils;
    }

    public List<Tag> findByBoard(Long boardId) {
        findAccessibleBoard(boardId);
        return tagRepository.findByBoardIdOrderByNameAsc(boardId);
    }

    public Tag create(Long boardId, String name, TagColor color) {
        Tag tag = new Tag();
        tag.setBoard(findAccessibleBoard(boardId));
        tag.setName(name.trim());
        tag.setColor(color);
        return tagRepository.save(tag);
    }

    public Tag update(Long id, String name, TagColor color) {
        Tag tag = findById(id);
        tag.setName(name.trim());
        tag.setColor(color);
        return tagRepository.save(tag);
    }

    @Transactional
    public void delete(Long id) {
        Tag tag = findById(id);
        tagRepository.removeTagFromAllCards(id);
        tagRepository.delete(tag);
    }

    public Tag findById(Long id) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tag não encontrada"));
        if (!hasBoardAccess(tag.getBoard().getId())) {
            throw new ResourceNotFoundException("Tag não encontrada");
        }
        return tag;
    }

    // Quem não é membro recebe 404, para não revelar que o board existe (OWASP A01).
    private Board findAccessibleBoard(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board não encontrado"));
        if (!hasBoardAccess(boardId)) {
            throw new ResourceNotFoundException("Board não encontrado");
        }
        return board;
    }

    private boolean hasBoardAccess(Long boardId) {
        return securityUtils.isAdmin()
                || boardRepository.existsByIdAndUsersEmail(boardId, securityUtils.getAuthenticatedEmail());
    }
}
