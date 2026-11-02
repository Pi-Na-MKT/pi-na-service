package com.pina.mkt_api.dtos.ActivityDTOs;

import com.pina.mkt_api.dtos.UserDTOs.UserSummaryDTO;
import com.pina.mkt_api.enums.ActivityType;

import java.time.LocalDateTime;

public record ActivityResponseDTO(
        Long id,
        ActivityType type,
        String detail,
        UserSummaryDTO user,
        LocalDateTime createdAt
) {
}
