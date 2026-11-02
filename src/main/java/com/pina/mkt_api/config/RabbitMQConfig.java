package com.pina.mkt_api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia do RabbitMQ usada pelo backend.
 * <p>
 * O backend publica "card.created" (consumida pelo calendar-service) e consome
 * "calendar.event.created" (resposta com o id do evento criado no Google).
 * Cada serviço declara a fila que ele consome. Os nomes de exchange e routing keys
 * precisam ser iguais aos do calendar-service.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "pina.events";
    public static final String DEAD_LETTER_EXCHANGE = "pina.events.dlx";

    public static final String CARD_CREATED_ROUTING_KEY = "card.created";

    public static final String CALENDAR_EVENT_CREATED_ROUTING_KEY = "calendar.event.created";
    public static final String CALENDAR_EVENT_CREATED_QUEUE = "mkt.calendar-event-created.q";
    public static final String CALENDAR_EVENT_CREATED_DLQ = "mkt.calendar-event-created.dlq";

    @Bean
    public DirectExchange eventsExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    // Mensagens que falharem após as tentativas configuradas vão para a DLQ em vez de se perderem.
    @Bean
    public Queue calendarEventCreatedQueue() {
        return QueueBuilder.durable(CALENDAR_EVENT_CREATED_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(CALENDAR_EVENT_CREATED_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue calendarEventCreatedDeadLetterQueue() {
        return QueueBuilder.durable(CALENDAR_EVENT_CREATED_DLQ).build();
    }

    @Bean
    public Binding calendarEventCreatedBinding() {
        return BindingBuilder.bind(calendarEventCreatedQueue())
                .to(eventsExchange())
                .with(CALENDAR_EVENT_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding calendarEventCreatedDeadLetterBinding() {
        return BindingBuilder.bind(calendarEventCreatedDeadLetterQueue())
                .to(deadLetterExchange())
                .with(CALENDAR_EVENT_CREATED_ROUTING_KEY);
    }

    // Usa o ObjectMapper do Spring para serializar as mensagens em JSON (inclui suporte a LocalDateTime).
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
