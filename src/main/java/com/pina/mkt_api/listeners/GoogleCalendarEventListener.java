package com.pina.mkt_api.listeners;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.events.CardCompletedEvent;
import com.pina.mkt_api.events.CardCreatedEvent;
import com.pina.mkt_api.events.CardMovedEvent;
import com.pina.mkt_api.integration.messaging.CardEventPublisher;
import com.pina.mkt_api.repositories.CardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class GoogleCalendarEventListener {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarEventListener.class);

    private final CardEventPublisher cardEventPublisher;
    private final CardRepository cardRepository;

    public GoogleCalendarEventListener(CardEventPublisher cardEventPublisher, CardRepository cardRepository) {
        this.cardEventPublisher = cardEventPublisher;
        this.cardRepository = cardRepository;
    }

    @EventListener
    public void onCardCreated(CardCreatedEvent event) {
        Card card = event.getCard();

        if (card.getDueDate() == null || card.getGoogleCalendarEventId() != null) return;

        String calendarId = card.getColumn().getBoard().getCompany().getGoogleCalendarId();
        if (calendarId == null) return;

        // Publica na fila em vez de chamar o calendar-service por HTTP: a criação do card não espera
        // o Google e, se o calendar-service estiver fora do ar, a mensagem aguarda na fila.
        // O id do evento volta depois pela fila de resposta (CalendarEventCreatedListener).
        try {
            cardEventPublisher.publishCardCreated(card, calendarId);
            log.info("Mensagem card.created publicada para o card id={}", card.getId());
        } catch (AmqpException e) {
            log.warn("Não foi possível publicar card.created para o card id={}: {}", card.getId(), e.getMessage());
            card.setCalendarSyncPending(true);
            cardRepository.save(card);
        }
    }

    @EventListener
    public void onCardMoved(CardMovedEvent event) {
        Card card = event.getCard();
        log.info("Card id={} movido da coluna id={} para a coluna id={}",
                card.getId(), event.getFromColumnId(), card.getColumn().getId());
    }

    @EventListener
    public void onCardCompleted(CardCompletedEvent event) {
        Card card = event.getCard();
        log.info("Card id={} '{}' marcado como concluído", card.getId(), card.getTitle());
    }
}
