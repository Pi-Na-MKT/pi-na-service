package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.*;
import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.enums.ActivityType;
import com.pina.mkt_api.enums.Priority;
import com.pina.mkt_api.events.CardCompletedEvent;
import com.pina.mkt_api.events.CardCreatedEvent;
import com.pina.mkt_api.events.CardMovedEvent;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.*;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CardService")
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private BoardColumnRepository columnRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BoardRepository boardRepository;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private CalendarIntegration calendarIntegration;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private CardActivityService activityService;

    @InjectMocks
    private CardService cardService;

    private Card buildCard(Long id, String title, boolean completed) {
        Company company = new Company();
        company.setId(1L);

        Board board = new Board();
        board.setId(1L);
        board.setCompany(company);

        BoardColumn column = new BoardColumn();
        column.setId(1L);
        column.setBoard(board);

        Card card = new Card();
        card.setId(id);
        card.setTitle(title);
        card.setPriority(Priority.HIGH);
        card.setPosition(1);
        card.setIsActive(true);
        card.setCompleted(completed);
        card.setColumn(column);
        return card;
    }

    @Nested
    @DisplayName("Testes do método createCard")
    class CreateCardTests {

        @Test
        @DisplayName("Deve criar card e publicar CardCreatedEvent")
        void deveCriarCardEPublicarEvento() {
            Board board = new Board();
            board.setId(1L);

            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);

            Card card = new Card();
            card.setTitle("Nova Tarefa");
            card.setPriority(Priority.HIGH);
            card.setPosition(1);

            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> {
                Card c = inv.getArgument(0);
                c.setId(10L);
                return c;
            });

            Card resultado = cardService.createCard(1L, card, null, null);

            Assertions.assertNotNull(resultado);
            Assertions.assertEquals("Nova Tarefa", resultado.getTitle());
            Mockito.verify(eventPublisher).publishEvent(Mockito.any(CardCreatedEvent.class));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando coluna não encontrada")
        void deveLancarExcecaoColunaNotFound() {
            Mockito.when(columnRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(
                    ResourceNotFoundException.class,
                    () -> cardService.createCard(99L, new Card(), null, null)
            );
            Mockito.verify(eventPublisher, Mockito.never()).publishEvent(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Testes do método findAllCards")
    class FindAllCardsTests {

        @Test
        @DisplayName("Admin deve retornar todos os cards")
        void adminDeveRetornarTodos() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.findAll()).thenReturn(List.of(
                    buildCard(1L, "Card 1", false),
                    buildCard(2L, "Card 2", false)
            ));

            List<Card> resultado = cardService.findAllCards();

            Assertions.assertEquals(2, resultado.size());
            Mockito.verify(cardRepository).findAll();
            Mockito.verify(cardRepository, Mockito.never()).findAccessibleByUserEmail(Mockito.any());
        }

        @Test
        @DisplayName("Não-admin deve retornar apenas cards acessíveis ao usuário")
        void naoAdminDeveRetornarApenasAcessiveis() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("user@email.com");
            Mockito.when(cardRepository.findAccessibleByUserEmail("user@email.com"))
                    .thenReturn(List.of(buildCard(1L, "Minha Tarefa", false)));

            List<Card> resultado = cardService.findAllCards();

            Assertions.assertEquals(1, resultado.size());
            Mockito.verify(cardRepository).findAccessibleByUserEmail("user@email.com");
            Mockito.verify(cardRepository, Mockito.never()).findAll();
        }
    }

    @Nested
    @DisplayName("Testes do método updateCard")
    class UpdateCardTests {

        @Test
        @DisplayName("Deve atualizar título sem alterar campos não informados")
        void deveAtualizarTituloSemAlterarOutros() {
            Card existente = buildCard(1L, "Título Antigo", false);
            existente.setDescription("Descrição existente");

            Card dados = new Card();
            dados.setTitle("Título Novo");

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.updateCard(1L, dados, null, null, false);

            Assertions.assertEquals("Título Novo", resultado.getTitle());
            Assertions.assertEquals("Descrição existente", resultado.getDescription());
            Mockito.verify(eventPublisher, Mockito.never()).publishEvent(Mockito.any());
        }

        @Test
        @DisplayName("Deve publicar CardCompletedEvent quando card muda de pendente para concluído")
        void devePublicarEventoAoConcluirCard() {
            Card existente = buildCard(1L, "Tarefa", false);

            Card dados = new Card();
            dados.setCompleted(true);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            cardService.updateCard(1L, dados, null, null, false);

            Mockito.verify(eventPublisher).publishEvent(Mockito.any(CardCompletedEvent.class));
        }

        @Test
        @DisplayName("Não deve publicar CardCompletedEvent quando card já estava concluído")
        void naoDevePublicarEventoSeJaConcluido() {
            Card existente = buildCard(1L, "Tarefa", true);

            Card dados = new Card();
            dados.setCompleted(true);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            cardService.updateCard(1L, dados, null, null, false);

            Mockito.verify(eventPublisher, Mockito.never()).publishEvent(Mockito.any(CardCompletedEvent.class));
        }
    }

    @Nested
    @DisplayName("Testes do método moveCard")
    class MoveCardTests {

        @Test
        @DisplayName("Deve mover card para outra coluna e publicar CardMovedEvent")
        void deveMoverCardEPublicarEvento() {
            Card card = buildCard(1L, "Tarefa", false);

            Board board = new Board();
            board.setId(1L);
            BoardColumn destino = new BoardColumn();
            destino.setId(2L);
            destino.setBoard(board);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(columnRepository.findById(2L)).thenReturn(Optional.of(destino));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.moveCard(1L, 2L, 0);

            Assertions.assertEquals(destino, resultado.getColumn());
            Assertions.assertEquals(0, resultado.getPosition());
            Mockito.verify(eventPublisher).publishEvent(Mockito.any(CardMovedEvent.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException ao mover para coluna de outro board")
        void deveLancarExcecaoParaColunaDeOutroBoard() {
            Card card = buildCard(1L, "Tarefa", false);

            Board outraBoard = new Board();
            outraBoard.setId(99L);
            BoardColumn colunaDiferente = new BoardColumn();
            colunaDiferente.setId(5L);
            colunaDiferente.setBoard(outraBoard);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(columnRepository.findById(5L)).thenReturn(Optional.of(colunaDiferente));

            Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> cardService.moveCard(1L, 5L, 0)
            );
            Mockito.verify(eventPublisher, Mockito.never()).publishEvent(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Testes do método deleteCard")
    class DeleteCardTests {

        @Test
        @DisplayName("Deve deletar card com sucesso")
        void deveDeletarCardComSucesso() {
            Card card = buildCard(1L, "Tarefa", false);
            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            cardService.deleteCard(1L);

            Mockito.verify(cardRepository).delete(card);
        }
    }

    @Nested
    @DisplayName("Testes do método findById")
    class FindByIdTests {

        @Test
        @DisplayName("Admin deve obter qualquer card")
        void adminDeveObter() {
            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(buildCard(1L, "Tarefa", false)));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            Card resultado = cardService.findById(1L);

            Assertions.assertEquals("Tarefa", resultado.getTitle());
        }

        @Test
        @DisplayName("Não-admin com acesso deve obter o card")
        void naoAdminComAcesso() {
            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(buildCard(1L, "Tarefa", false)));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(cardRepository.countCardAccessForUser(1L, "u@e.com")).thenReturn(1L);

            Card resultado = cardService.findById(1L);

            Assertions.assertEquals("Tarefa", resultado.getTitle());
        }

        @Test
        @DisplayName("Não-admin sem acesso deve receber ResourceNotFoundException")
        void naoAdminSemAcesso() {
            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(buildCard(1L, "Tarefa", false)));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(cardRepository.countCardAccessForUser(1L, "u@e.com")).thenReturn(0L);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> cardService.findById(1L));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o card não existe")
        void cardNaoExiste() {
            Mockito.when(cardRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> cardService.findById(99L));
        }
    }

    @Nested
    @DisplayName("Testes do método findByColumn")
    class FindByColumnTests {

        @Test
        @DisplayName("Admin deve obter os cards da coluna diretamente")
        void adminDeveObter() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.findByColumnId(1L)).thenReturn(List.of(buildCard(1L, "T", false)));

            List<Card> resultado = cardService.findByColumn(1L);

            Assertions.assertEquals(1, resultado.size());
            Mockito.verify(columnRepository, Mockito.never()).findById(Mockito.any());
        }

        @Test
        @DisplayName("Não-admin com acesso deve obter os cards da coluna")
        void naoAdminComAcesso() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);

            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(boardRepository.existsByIdAndUsersEmail(1L, "u@e.com")).thenReturn(true);
            Mockito.when(cardRepository.findByColumnId(1L)).thenReturn(List.of(buildCard(1L, "T", false)));

            List<Card> resultado = cardService.findByColumn(1L);

            Assertions.assertEquals(1, resultado.size());
        }

        @Test
        @DisplayName("Não-admin sem acesso deve receber ResourceNotFoundException")
        void naoAdminSemAcesso() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);

            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(boardRepository.existsByIdAndUsersEmail(1L, "u@e.com")).thenReturn(false);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> cardService.findByColumn(1L));
        }

        @Test
        @DisplayName("Não-admin com coluna inexistente deve receber ResourceNotFoundException")
        void colunaInexistente() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(columnRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> cardService.findByColumn(99L));
        }
    }

    @Nested
    @DisplayName("Testes do método createGoogleCalendarEvent")
    class CreateGoogleCalendarEventTests {

        @Test
        @DisplayName("Deve criar o evento no Google Calendar com sucesso")
        void deveCriarEventoComSucesso() throws Exception {
            Card card = buildCard(1L, "Tarefa", false);
            card.setDueDate(LocalDateTime.now().plusDays(1));
            card.getColumn().getBoard().getCompany().setGoogleCalendarId("cal-123");

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(calendarIntegration.createEventForCard("cal-123", card)).thenReturn("evt-1");
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.createGoogleCalendarEvent(1L);

            Assertions.assertEquals("evt-1", resultado.getGoogleCalendarEventId());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando o card não tem prazo")
        void deveLancarExcecaoSemPrazo() {
            Card card = buildCard(1L, "Tarefa", false);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            Assertions.assertThrows(BusinessRuleException.class, () -> cardService.createGoogleCalendarEvent(1L));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando a empresa não tem calendário vinculado")
        void deveLancarExcecaoSemCalendario() {
            Card card = buildCard(1L, "Tarefa", false);
            card.setDueDate(LocalDateTime.now().plusDays(1));

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            Assertions.assertThrows(BusinessRuleException.class, () -> cardService.createGoogleCalendarEvent(1L));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando o card já possui evento vinculado")
        void deveLancarExcecaoEventoJaExiste() {
            Card card = buildCard(1L, "Tarefa", false);
            card.setDueDate(LocalDateTime.now().plusDays(1));
            card.getColumn().getBoard().getCompany().setGoogleCalendarId("cal-123");
            card.setGoogleCalendarEventId("evt-existente");

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            Assertions.assertThrows(BusinessRuleException.class, () -> cardService.createGoogleCalendarEvent(1L));
        }
    }

    @Nested
    @DisplayName("Testes de createCard com usuários atribuídos")
    class CreateCardWithAssignedUsersTests {

        @Test
        @DisplayName("Deve criar card atribuindo usuários membros do board")
        void deveCriarComUsuariosMembros() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);
            Card card = new Card();
            card.setTitle("Com responsáveis");

            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(boardRepository.findMemberIdsByBoardId(1L)).thenReturn(List.of(1L, 2L));
            Mockito.when(userRepository.findAllById(List.of(1L, 2L)))
                    .thenReturn(List.of(new User(), new User()));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.createCard(1L, card, List.of(1L, 2L), null);

            Assertions.assertEquals(2, resultado.getAssignedUsers().size());
            Mockito.verify(eventPublisher).publishEvent(Mockito.any(CardCreatedEvent.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando há usuário não-membro do board")
        void deveLancarExcecaoUsuarioNaoMembro() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);
            Card card = new Card();
            card.setTitle("Com responsáveis");

            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(boardRepository.findMemberIdsByBoardId(1L)).thenReturn(List.of(1L));

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> cardService.createCard(1L, card, List.of(3L), null));
            Mockito.verify(eventPublisher, Mockito.never()).publishEvent(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Histórico de atividades e tags")
    class ActivityAndTagTests {

        private User user(Long id, String name) {
            User u = new User();
            u.setId(id);
            u.setName(name);
            return u;
        }

        private Tag tag(Long id, String name, Board board) {
            Tag t = new Tag();
            t.setId(id);
            t.setName(name);
            t.setBoard(board);
            return t;
        }

        @Test
        @DisplayName("Deve registrar CREATED ao criar card")
        void deveRegistrarCriacao() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn column = new BoardColumn();
            column.setId(1L);
            column.setBoard(board);

            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(column));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.createCard(1L, new Card(), null, null);

            Mockito.verify(activityService).record(resultado, ActivityType.CREATED, null);
        }

        @Test
        @DisplayName("Deve registrar COMPLETED ao concluir e REOPENED ao reabrir")
        void deveRegistrarConclusaoEReabertura() {
            Card existente = buildCard(1L, "Tarefa", false);
            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card concluir = new Card();
            concluir.setCompleted(true);
            cardService.updateCard(1L, concluir, null, null, false);

            Card reabrir = new Card();
            reabrir.setCompleted(false);
            cardService.updateCard(1L, reabrir, null, null, false);

            Mockito.verify(activityService).record(existente, ActivityType.COMPLETED, null);
            Mockito.verify(activityService).record(existente, ActivityType.REOPENED, null);
        }

        @Test
        @DisplayName("Deve registrar só os responsáveis que entraram e saíram")
        void deveRegistrarDiferencaDeResponsaveis() {
            Card existente = buildCard(1L, "Tarefa", false);
            existente.setAssignedUsers(List.of(user(1L, "Ana"), user(2L, "Bruno")));

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(boardRepository.findMemberIdsByBoardId(1L)).thenReturn(List.of(1L, 2L, 3L));
            Mockito.when(userRepository.findAllById(List.of(2L, 3L)))
                    .thenReturn(List.of(user(2L, "Bruno"), user(3L, "Carla")));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            cardService.updateCard(1L, new Card(), List.of(2L, 3L), null, false);

            Mockito.verify(activityService).record(existente, ActivityType.ASSIGNEE_ADDED, "Carla");
            Mockito.verify(activityService).record(existente, ActivityType.ASSIGNEE_REMOVED, "Ana");
            Mockito.verifyNoMoreInteractions(activityService);
        }

        @Test
        @DisplayName("Deve aplicar tags do board e registrar TAG_ADDED")
        void deveAplicarTagsDoBoard() {
            Card existente = buildCard(1L, "Tarefa", false);
            Board board = existente.getColumn().getBoard();

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(tagRepository.findAllById(List.of(7L))).thenReturn(List.of(tag(7L, "Campanha", board)));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            Card resultado = cardService.updateCard(1L, new Card(), null, List.of(7L), false);

            Assertions.assertEquals(1, resultado.getTags().size());
            Mockito.verify(activityService).record(existente, ActivityType.TAG_ADDED, "Campanha");
        }

        @Test
        @DisplayName("Deve recusar tag de outro board")
        void deveRecusarTagDeOutroBoard() {
            Card existente = buildCard(1L, "Tarefa", false);
            Board outro = new Board();
            outro.setId(99L);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(tagRepository.findAllById(List.of(8L))).thenReturn(List.of(tag(8L, "Outra", outro)));

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> cardService.updateCard(1L, new Card(), null, List.of(8L), false));
            Mockito.verify(cardRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Deve registrar MOVED com o nome da coluna de destino")
        void deveRegistrarMovimentacao() {
            Card card = buildCard(1L, "Tarefa", false);
            BoardColumn destino = new BoardColumn();
            destino.setId(2L);
            destino.setName("Em andamento");
            destino.setBoard(card.getColumn().getBoard());

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(columnRepository.findById(2L)).thenReturn(Optional.of(destino));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            cardService.moveCard(1L, 2L, 0);

            Mockito.verify(activityService).record(card, ActivityType.MOVED, "Em andamento");
        }

        @Test
        @DisplayName("Não deve registrar MOVED ao reordenar na mesma coluna")
        void naoDeveRegistrarReordenacao() {
            Card card = buildCard(1L, "Tarefa", false);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(card.getColumn()));
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

            cardService.moveCard(1L, 1L, 3);

            Mockito.verifyNoInteractions(activityService);
        }
    }

    @Nested
    @DisplayName("Reordenação das posições ao mover")
    class ReorderOnMoveTests {

        private Card cardNa(BoardColumn coluna, Long id, int posicao) {
            Card c = new Card();
            c.setId(id);
            c.setPosition(posicao);
            c.setIsActive(true);
            c.setColumn(coluna);
            return c;
        }

        private BoardColumn coluna(Long id, Board board) {
            BoardColumn col = new BoardColumn();
            col.setId(id);
            col.setName("Coluna " + id);
            col.setBoard(board);
            return col;
        }

        @BeforeEach
        void stubsComuns() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(Mockito.any(Card.class))).thenAnswer(inv -> inv.getArgument(0));
        }

        @Test
        @DisplayName("Deve renumerar a coluna de destino e fechar o espaço na coluna de origem")
        void deveRenumerarOrigemEDestino() {
            Board board = new Board();
            board.setId(1L);
            BoardColumn origem = coluna(1L, board);
            BoardColumn destino = coluna(2L, board);

            Card x = cardNa(origem, 10L, 0);
            Card movido = cardNa(origem, 11L, 1);
            Card y = cardNa(origem, 12L, 2);
            Card a = cardNa(destino, 20L, 0);
            Card b = cardNa(destino, 21L, 1);

            Mockito.when(cardRepository.findById(11L)).thenReturn(Optional.of(movido));
            Mockito.when(columnRepository.findById(2L)).thenReturn(Optional.of(destino));
            Mockito.when(cardRepository.findByColumnId(1L)).thenReturn(List.of(x, movido, y));
            Mockito.when(cardRepository.findByColumnId(2L)).thenReturn(List.of(b, a));

            cardService.moveCard(11L, 2L, 1);

            Assertions.assertEquals(0, a.getPosition());
            Assertions.assertEquals(1, movido.getPosition());
            Assertions.assertEquals(2, b.getPosition());
            Assertions.assertEquals(0, x.getPosition());
            Assertions.assertEquals(1, y.getPosition());
            Assertions.assertEquals(destino, movido.getColumn());
            // Só quem mudou de posição é salvo junto (o card movido é salvo à parte).
            Mockito.verify(cardRepository).saveAll(List.of(b, y));
        }

        @Test
        @DisplayName("Deve reordenar dentro da mesma coluna")
        void deveReordenarNaMesmaColuna() {
            Card movido = buildCard(1L, "Movido", false);
            BoardColumn col = movido.getColumn();
            movido.setPosition(0);
            Card b = cardNa(col, 2L, 1);
            Card c = cardNa(col, 3L, 2);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(movido));
            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(col));
            Mockito.when(cardRepository.findByColumnId(1L)).thenReturn(List.of(movido, b, c));

            cardService.moveCard(1L, 1L, 2);

            Assertions.assertEquals(0, b.getPosition());
            Assertions.assertEquals(1, c.getPosition());
            Assertions.assertEquals(2, movido.getPosition());
        }

        @Test
        @DisplayName("Posição acima do fim coloca o card por último; inativos ficam depois dos visíveis")
        void devePosicionarNoFimEManterInativosNoFinal() {
            Card movido = buildCard(1L, "Movido", false);
            BoardColumn col = movido.getColumn();
            Card inativo = cardNa(col, 2L, 0);
            inativo.setIsActive(false);
            Card a = cardNa(col, 3L, 1);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(movido));
            Mockito.when(columnRepository.findById(1L)).thenReturn(Optional.of(col));
            Mockito.when(cardRepository.findByColumnId(1L)).thenReturn(List.of(inativo, a, movido));

            cardService.moveCard(1L, 1L, 99);

            Assertions.assertEquals(0, a.getPosition());
            Assertions.assertEquals(1, movido.getPosition());
            Assertions.assertEquals(2, inativo.getPosition());
        }
    }

    @Nested
    @DisplayName("Testes da saída de responsáveis do board")
    class ResponsaveisForaDoBoardTests {

        private User buildUsuario(Long id, String nome) {
            User user = new User();
            user.setId(id);
            user.setName(nome);
            return user;
        }

        @Test
        @DisplayName("Tira a pessoa do card e registra no histórico")
        void tiraDoCardERegistra() {
            User fica = buildUsuario(1L, "Fica");
            User sai = buildUsuario(2L, "Sai");
            Card card = new Card();
            card.setAssignedUsers(new ArrayList<>(List.of(fica, sai)));

            Mockito.when(cardRepository.findByBoardIdAndAssignedUserIds(5L, List.of(2L))).thenReturn(List.of(card));
            Mockito.when(cardRepository.save(card)).thenReturn(card);

            cardService.unassignFromBoard(5L, List.of(2L));

            Assertions.assertEquals(List.of(fica), card.getAssignedUsers());
            Mockito.verify(activityService).record(card, ActivityType.ASSIGNEE_REMOVED, "Sai");
        }

        @Test
        @DisplayName("Na correção ao subir a aplicação, mantém só os membros do board")
        void corrigeCardsAntigos() {
            User membro = buildUsuario(1L, "Membro");
            User exMembro = buildUsuario(2L, "Ex-membro");
            Board board = new Board();
            board.setUsers(List.of(membro));
            BoardColumn coluna = new BoardColumn();
            coluna.setBoard(board);
            Card card = new Card();
            card.setColumn(coluna);
            card.setAssignedUsers(new ArrayList<>(List.of(membro, exMembro)));

            Mockito.when(cardRepository.findWithAssigneesOutsideBoard()).thenReturn(List.of(card));

            Assertions.assertEquals(1, cardService.removeAssigneesOutsideBoard());
            Assertions.assertEquals(List.of(membro), card.getAssignedUsers());
            Mockito.verify(cardRepository).saveAll(List.of(card));
            Mockito.verifyNoInteractions(activityService);
        }
    }

    @Nested
    @DisplayName("Testes de remover o prazo")
    class RemoverPrazoTests {

        @Test
        @DisplayName("Apaga o prazo só quando isso é pedido")
        void apagaPrazoQuandoPedido() {
            Card card = new Card();
            card.setId(1L);
            card.setDueDate(LocalDateTime.of(2026, 12, 1, 0, 0));
            Board board = new Board();
            board.setId(1L);
            BoardColumn coluna = new BoardColumn();
            coluna.setBoard(board);
            card.setColumn(coluna);

            Mockito.when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(cardRepository.save(card)).thenReturn(card);

            cardService.updateCard(1L, new Card(), null, null, false);
            Assertions.assertNotNull(card.getDueDate());

            cardService.updateCard(1L, new Card(), null, null, true);
            Assertions.assertNull(card.getDueDate());
        }
    }
}
