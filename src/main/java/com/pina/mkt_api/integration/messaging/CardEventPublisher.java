package com.pina.mkt_api.integration.messaging;

import com.pina.mkt_api.config.RabbitMQConfig;
import com.pina.mkt_api.entities.Card;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Producer: publica no RabbitMQ os eventos de card que interessam a outros serviços. */
@Component
public class CardEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public CardEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishCardCreated(Card card, String calendarId) {
        CardCreatedMessage message = new CardCreatedMessage(
                card.getId(), calendarId, card.getTitle(), card.getDescription(), card.getDueDate());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.CARD_CREATED_ROUTING_KEY, message);
    }
}
