package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.CardComment;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.exceptions.ForbiddenException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.CardCommentRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

// Comentários seguem o acesso ao card: quem vê o card pode ler e comentar.
// Só o autor edita; o autor ou um ADMIN pode excluir.
@Service
public class CardCommentService {

    private final CardCommentRepository commentRepository;
    private final CardService cardService;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public CardCommentService(CardCommentRepository commentRepository, CardService cardService,
                              UserRepository userRepository, SecurityUtils securityUtils) {
        this.commentRepository = commentRepository;
        this.cardService = cardService;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    public List<CardComment> findByCard(Long cardId) {
        cardService.findById(cardId);
        return commentRepository.findByCardIdOrderByCreatedAtDesc(cardId);
    }

    public CardComment create(Long cardId, String content) {
        Card card = cardService.findById(cardId);
        User author = userRepository.findByEmail(securityUtils.getAuthenticatedEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        CardComment comment = new CardComment();
        comment.setCard(card);
        comment.setAuthor(author);
        comment.setContent(content.trim());
        return commentRepository.save(comment);
    }

    public CardComment update(Long id, String content) {
        CardComment comment = findAccessible(id);
        if (!isAuthor(comment)) {
            throw new ForbiddenException("Só o autor pode editar este comentário.");
        }
        comment.setContent(content.trim());
        comment.setEditedAt(LocalDateTime.now());
        return commentRepository.save(comment);
    }

    public void delete(Long id) {
        CardComment comment = findAccessible(id);
        if (!isAuthor(comment) && !securityUtils.isAdmin()) {
            throw new ForbiddenException("Só o autor ou um administrador pode excluir este comentário.");
        }
        commentRepository.delete(comment);
    }

    // Busca o comentário e confirma que o usuário ainda tem acesso ao card dele.
    private CardComment findAccessible(Long id) {
        CardComment comment = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comentário não encontrado"));
        cardService.findById(comment.getCard().getId());
        return comment;
    }

    private boolean isAuthor(CardComment comment) {
        return comment.getAuthor() != null
                && comment.getAuthor().getEmail().equalsIgnoreCase(securityUtils.getAuthenticatedEmail());
    }
}
