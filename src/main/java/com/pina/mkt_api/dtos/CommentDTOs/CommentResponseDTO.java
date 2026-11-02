package com.pina.mkt_api.dtos.CommentDTOs;

import com.pina.mkt_api.dtos.UserDTOs.UserSummaryDTO;

import java.time.LocalDateTime;

public record CommentResponseDTO(
        Long id,
        String content,
        UserSummaryDTO author,
        LocalDateTime createdAt,
        LocalDateTime editedAt
) {
}
