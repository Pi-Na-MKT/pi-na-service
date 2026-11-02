package com.pina.mkt_api.listeners;

import com.pina.mkt_api.config.RabbitMQConfig;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.integration.messaging.CalendarEventCreatedMessage;
import com.pina.mkt_api.repositories.CardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Consumer: recebe do calendar-service o id do evento criado no Google e grava no card. */
@Component
public class CalendarEventCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(CalendarEventCreatedListener.class);

    private final CardRepository cardRepository;

    public CalendarEventCreatedListener(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.CALENDAR_EVENT_CREATED_QUEUE)
    public void onCalendarEventCreated(CalendarEventCreatedMessage message) {
        Optional<Card> found = cardRepository.findById(message.cardId());
        if (found.isEmpty()) {
            log.warn("Card id={} não encontrado para vincular o evento do Google Calendar", message.cardId());
            return;
        }

        Card card = found.get();

        // O broker pode entregar a mesma mensagem mais de uma vez; nesse caso não sobrescreve o vínculo.
        if (card.getGoogleCalendarEventId() != null) {
            log.info("Card id={} já possui evento do Google Calendar vinculado; mensagem ignorada", card.getId());
            return;
        }

        card.setGoogleCalendarEventId(message.eventId());
        cardRepository.save(card);
        log.info("Evento do Google Calendar vinculado ao card id={}", card.getId());
    }
}
