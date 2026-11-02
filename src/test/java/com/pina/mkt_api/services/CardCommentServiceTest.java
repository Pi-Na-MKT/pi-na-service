package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.CardComment;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.exceptions.ForbiddenException;
import com.pina.mkt_api.repositories.CardCommentRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CardCommentService")
class CardCommentServiceTest {

    @Mock
    private CardCommentRepository commentRepository;
    @Mock
    private CardService cardService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private CardCommentService commentService;

    private User user(String email) {
        User u = new User();
        u.setEmail(email);
        return u;
    }

    private CardComment comment(User author) {
        Card card = new Card();
        card.setId(1L);
        CardComment comment = new CardComment();
        comment.setId(10L);
        comment.setCard(card);
        comment.setAuthor(author);
        comment.setContent("Texto original");
        return comment;
    }

    @Test
    @DisplayName("Deve criar comentário com o usuário autenticado como autor")
    void deveCriarComAutorAutenticado() {
        User autor = user("ana@email.com");
        Mockito.when(cardService.findById(1L)).thenReturn(new Card());
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("ana@email.com");
        Mockito.when(userRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(autor));
        Mockito.when(commentRepository.save(Mockito.any(CardComment.class))).thenAnswer(inv -> inv.getArgument(0));

        CardComment salvo = commentService.create(1L, "  Já revisei as artes. ");

        Assertions.assertEquals(autor, salvo.getAuthor());
        Assertions.assertEquals("Já revisei as artes.", salvo.getContent());
    }

    @Test
    @DisplayName("Autor deve editar o próprio comentário e marcar como editado")
    void autorDeveEditar() {
        CardComment existente = comment(user("ana@email.com"));
        Mockito.when(commentRepository.findById(10L)).thenReturn(Optional.of(existente));
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("ana@email.com");
        Mockito.when(commentRepository.save(Mockito.any(CardComment.class))).thenAnswer(inv -> inv.getArgument(0));

        CardComment salvo = commentService.update(10L, "Texto novo");

        Assertions.assertEquals("Texto novo", salvo.getContent());
        Assertions.assertNotNull(salvo.getEditedAt());
    }

    @Test
    @DisplayName("Quem não é o autor não pode editar")
    void naoAutorNaoEdita() {
        CardComment existente = comment(user("ana@email.com"));
        Mockito.when(commentRepository.findById(10L)).thenReturn(Optional.of(existente));
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("bruno@email.com");

        Assertions.assertThrows(ForbiddenException.class, () -> commentService.update(10L, "Outro texto"));
        Mockito.verify(commentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    @DisplayName("ADMIN pode excluir comentário de outra pessoa")
    void adminExcluiComentarioDeOutro() {
        CardComment existente = comment(user("ana@email.com"));
        Mockito.when(commentRepository.findById(10L)).thenReturn(Optional.of(existente));
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("admin@email.com");
        Mockito.when(securityUtils.isAdmin()).thenReturn(true);

        commentService.delete(10L);

        Mockito.verify(commentRepository).delete(existente);
    }

    @Test
    @DisplayName("Quem não é autor nem ADMIN não pode excluir")
    void naoAutorNaoExclui() {
        CardComment existente = comment(user("ana@email.com"));
        Mockito.when(commentRepository.findById(10L)).thenReturn(Optional.of(existente));
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("bruno@email.com");
        Mockito.when(securityUtils.isAdmin()).thenReturn(false);

        Assertions.assertThrows(ForbiddenException.class, () -> commentService.delete(10L));
        Mockito.verify(commentRepository, Mockito.never()).delete(Mockito.any());
    }
}
