package com.pina.mkt_api.integration.messaging;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.repositories.CardRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;

import java.net.ConnectException;
import java.time.LocalDateTime;
import java.util.List;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CalendarPublishRetryJob")
class CalendarPublishRetryJobTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private CardEventPublisher cardEventPublisher;

    @InjectMocks
    private CalendarPublishRetryJob job;

    private Card buildCardPendente(LocalDateTime dueDate) {
        Company company = new Company();
        company.setGoogleCalendarId("cal-1");
        Board board = new Board();
        board.setCompany(company);
        BoardColumn column = new BoardColumn();
        column.setBoard(board);

        Card card = new Card();
        card.setId(1L);
        card.setDueDate(dueDate);
        card.setColumn(column);
        card.setCalendarSyncPending(true);
        return card;
    }

    @Test
    @DisplayName("Publica de novo e tira a pendência")
    void publicaETiraPendencia() {
        Card card = buildCardPendente(LocalDateTime.of(2026, 12, 1, 0, 0));
        Mockito.when(cardRepository.findByCalendarSyncPendingTrue()).thenReturn(List.of(card));

        job.retryPending();

        Mockito.verify(cardEventPublisher).publishCardCreated(card, "cal-1");
        Assertions.assertFalse(card.getCalendarSyncPending());
        Mockito.verify(cardRepository).save(card);
    }

    @Test
    @DisplayName("Com o broker fora do ar, mantém a pendência e para a rodada")
    void brokerForaDoArMantemPendencia() {
        Card primeiro = buildCardPendente(LocalDateTime.of(2026, 12, 1, 0, 0));
        Card segundo = buildCardPendente(LocalDateTime.of(2026, 12, 2, 0, 0));
        Mockito.when(cardRepository.findByCalendarSyncPendingTrue()).thenReturn(List.of(primeiro, segundo));
        Mockito.doThrow(new AmqpConnectException(new ConnectException("broker fora do ar")))
                .when(cardEventPublisher).publishCardCreated(primeiro, "cal-1");

        job.retryPending();

        Assertions.assertTrue(primeiro.getCalendarSyncPending());
        Mockito.verify(cardEventPublisher, Mockito.never()).publishCardCreated(segundo, "cal-1");
        Mockito.verify(cardRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    @DisplayName("Sem prazo ou com evento já criado, só tira a pendência")
    void semNecessidadeNaoPublica() {
        Card semPrazo = buildCardPendente(null);
        Card comEvento = buildCardPendente(LocalDateTime.of(2026, 12, 1, 0, 0));
        comEvento.setGoogleCalendarEventId("evento-1");
        Mockito.when(cardRepository.findByCalendarSyncPendingTrue()).thenReturn(List.of(semPrazo, comEvento));

        job.retryPending();

        Mockito.verifyNoInteractions(cardEventPublisher);
        Assertions.assertFalse(semPrazo.getCalendarSyncPending());
        Assertions.assertFalse(comEvento.getCalendarSyncPending());
    }
}
