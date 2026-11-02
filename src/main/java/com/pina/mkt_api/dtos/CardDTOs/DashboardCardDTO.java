package com.pina.mkt_api.dtos.CardDTOs;

import com.pina.mkt_api.dtos.UserDTOs.UserSummaryDTO;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.enums.Priority;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Card resumido para o Dashboard: só o que os indicadores e gráficos usam")
public record DashboardCardDTO(
        Long id,
        String title,
        Priority priority,
        Boolean completed,
        LocalDateTime createdAt,
        LocalDateTime dueDate,

        @Schema(description = "Empresa do board em que o card está")
        Long companyId,

        List<UserSummaryDTO> assignedUsers
) {
    public static DashboardCardDTO from(Card card) {
        List<UserSummaryDTO> assignedUsers = card.getAssignedUsers() == null ? List.of()
                : card.getAssignedUsers().stream().map(UserSummaryDTO::from).toList();
        return new DashboardCardDTO(
                card.getId(), card.getTitle(), card.getPriority(), card.getCompleted(),
                card.getCreatedAt(), card.getDueDate(),
                card.getColumn().getBoard().getCompany().getId(),
                assignedUsers
        );
    }
}
