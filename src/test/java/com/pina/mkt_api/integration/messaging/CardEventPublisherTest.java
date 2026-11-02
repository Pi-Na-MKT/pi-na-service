package com.pina.mkt_api.integration.messaging;

import com.pina.mkt_api.config.RabbitMQConfig;
import com.pina.mkt_api.entities.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CardEventPublisher")
class CardEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private CardEventPublisher publisher;

    @Test
    @DisplayName("Deve publicar card.created na exchange com os dados do card")
    void devePublicarCardCreatedComOsDadosDoCard() {
        Card card = new Card();
        card.setId(10L);
        card.setTitle("Postar campanha");
        card.setDescription("Reels de lançamento");
        card.setDueDate(LocalDateTime.of(2026, 9, 10, 9, 0));

        publisher.publishCardCreated(card, "cal-1");

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CARD_CREATED_ROUTING_KEY,
                new CardCreatedMessage(10L, "cal-1", "Postar campanha", "Reels de lançamento",
                        LocalDateTime.of(2026, 9, 10, 9, 0)));
    }
}
