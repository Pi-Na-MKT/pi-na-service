package com.pina.mkt_api.listeners;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.integration.messaging.CalendarEventCreatedMessage;
import com.pina.mkt_api.repositories.CardRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CalendarEventCreatedListener")
class CalendarEventCreatedListenerTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CalendarEventCreatedListener listener;

    @Test
    @DisplayName("Deve gravar o id do evento no card")
    void deveGravarIdDoEventoNoCard() {
        Card card = new Card();
        card.setId(10L);
        when(cardRepository.findById(10L)).thenReturn(Optional.of(card));

        listener.onCalendarEventCreated(new CalendarEventCreatedMessage(10L, "evt-123"));

        Assertions.assertEquals("evt-123", card.getGoogleCalendarEventId());
        verify(cardRepository).save(card);
    }

    @Test
    @DisplayName("Deve ignorar a mensagem quando o card já possui evento vinculado")
    void deveIgnorarQuandoCardJaPossuiEvento() {
        Card card = new Card();
        card.setId(10L);
        card.setGoogleCalendarEventId("evt-antigo");
        when(cardRepository.findById(10L)).thenReturn(Optional.of(card));

        listener.onCalendarEventCreated(new CalendarEventCreatedMessage(10L, "evt-123"));

        Assertions.assertEquals("evt-antigo", card.getGoogleCalendarEventId());
        verify(cardRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve ignorar a mensagem quando o card não existe")
    void deveIgnorarQuandoCardNaoExiste() {
        when(cardRepository.findById(99L)).thenReturn(Optional.empty());

        Assertions.assertDoesNotThrow(() ->
                listener.onCalendarEventCreated(new CalendarEventCreatedMessage(99L, "evt-123")));

        verify(cardRepository, never()).save(any());
    }
}
