package com.pina.mkt_api.listeners;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.events.CardCreatedEvent;
import com.pina.mkt_api.integration.messaging.CardEventPublisher;
import com.pina.mkt_api.repositories.CardRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;

import java.net.ConnectException;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe GoogleCalendarEventListener")
class GoogleCalendarEventListenerTest {

    @Mock
    private CardEventPublisher cardEventPublisher;
    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private GoogleCalendarEventListener listener;

    private Card buildCard(LocalDateTime dueDate, String calendarId) {
        Company company = new Company();
        company.setId(1L);
        company.setGoogleCalendarId(calendarId);

        Board board = new Board();
        board.setId(1L);
        board.setCompany(company);

        BoardColumn column = new BoardColumn();
        column.setId(1L);
        column.setBoard(board);

        Card card = new Card();
        card.setId(10L);
        card.setTitle("Postar campanha");
        card.setDueDate(dueDate);
        card.setColumn(column);
        return card;
    }

    @Nested
    @DisplayName("Testes do método onCardCreated")
    class OnCardCreatedTests {

        @Test
        @DisplayName("Deve publicar card.created quando o card tem prazo e a empresa tem calendário")
        void devePublicarQuandoCardTemPrazoEEmpresaTemCalendario() {
            Card card = buildCard(LocalDateTime.of(2026, 9, 10, 9, 0), "cal-1");

            listener.onCardCreated(new CardCreatedEvent(this, card));

            verify(cardEventPublisher).publishCardCreated(card, "cal-1");
        }

        @Test
        @DisplayName("Não deve publicar quando o card não tem prazo")
        void naoDevePublicarSemPrazo() {
            Card card = buildCard(null, "cal-1");

            listener.onCardCreated(new CardCreatedEvent(this, card));

            verify(cardEventPublisher, never()).publishCardCreated(any(), anyString());
        }

        @Test
        @DisplayName("Não deve publicar quando a empresa não tem calendário vinculado")
        void naoDevePublicarSemCalendarioDaEmpresa() {
            Card card = buildCard(LocalDateTime.of(2026, 9, 10, 9, 0), null);

            listener.onCardCreated(new CardCreatedEvent(this, card));

            verify(cardEventPublisher, never()).publishCardCreated(any(), anyString());
        }

        @Test
        @DisplayName("Não deve publicar quando o card já possui evento no Google Calendar")
        void naoDevePublicarQuandoJaPossuiEvento() {
            Card card = buildCard(LocalDateTime.of(2026, 9, 10, 9, 0), "cal-1");
            card.setGoogleCalendarEventId("evt-1");

            listener.onCardCreated(new CardCreatedEvent(this, card));

            verify(cardEventPublisher, never()).publishCardCreated(any(), anyString());
        }

        @Test
        @DisplayName("Não deve propagar erro quando o broker está indisponível")
        void naoDevePropagarErroDoBroker() {
            Card card = buildCard(LocalDateTime.of(2026, 9, 10, 9, 0), "cal-1");
            doThrow(new AmqpConnectException(new ConnectException("broker fora do ar")))
                    .when(cardEventPublisher).publishCardCreated(card, "cal-1");

            Assertions.assertDoesNotThrow(() -> listener.onCardCreated(new CardCreatedEvent(this, card)));
            Assertions.assertTrue(card.getCalendarSyncPending());
            verify(cardRepository).save(card);
        }
    }
}
