package com.pina.mkt_api.integration.messaging;

import java.time.LocalDateTime;

/**
 * Mensagem publicada quando um card com prazo é criado. Leva todos os dados de que o
 * calendar-service precisa para criar o evento, sem consultar o backend.
 */
public record CardCreatedMessage(Long cardId, String calendarId, String title, String description,
                                 LocalDateTime dueDate) {
}
