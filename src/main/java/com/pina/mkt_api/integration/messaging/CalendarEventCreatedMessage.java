package com.pina.mkt_api.integration.messaging;

/** Resposta do calendar-service: o evento do Google Calendar foi criado para o card. */
public record CalendarEventCreatedMessage(Long cardId, String eventId) {
}
