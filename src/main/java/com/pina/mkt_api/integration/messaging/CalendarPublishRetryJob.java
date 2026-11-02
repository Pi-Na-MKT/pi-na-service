package com.pina.mkt_api.integration.messaging;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.repositories.CardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Publica de novo os cards cujo envio para a fila falhou porque o broker estava fora do ar. */
@Component
public class CalendarPublishRetryJob {

    private static final Logger log = LoggerFactory.getLogger(CalendarPublishRetryJob.class);

    private final CardRepository cardRepository;
    private final CardEventPublisher cardEventPublisher;

    public CalendarPublishRetryJob(CardRepository cardRepository, CardEventPublisher cardEventPublisher) {
        this.cardRepository = cardRepository;
        this.cardEventPublisher = cardEventPublisher;
    }

    @Scheduled(fixedDelayString = "${calendar.publish.retry-delay-ms:60000}",
            initialDelayString = "${calendar.publish.retry-delay-ms:60000}")
    public void retryPending() {
        for (Card card : cardRepository.findByCalendarSyncPendingTrue()) {
            try {
                publishIfStillNeeded(card);
            } catch (AmqpException e) {
                // Com o broker fora do ar, os próximos também falhariam: tenta na próxima rodada.
                log.warn("Broker indisponível; card id={} segue pendente: {}", card.getId(), e.getMessage());
                return;
            }
            card.setCalendarSyncPending(false);
            cardRepository.save(card);
        }
    }

    // Enquanto o card esperava, o prazo pode ter saído, ou o evento ter sido criado manualmente.
    private void publishIfStillNeeded(Card card) {
        String calendarId = card.getColumn().getBoard().getCompany().getGoogleCalendarId();
        if (card.getDueDate() == null || card.getGoogleCalendarEventId() != null || calendarId == null) return;
        cardEventPublisher.publishCardCreated(card, calendarId);
        log.info("Mensagem card.created reenviada para o card id={}", card.getId());
    }
}
