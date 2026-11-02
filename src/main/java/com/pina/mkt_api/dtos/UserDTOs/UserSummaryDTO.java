package com.pina.mkt_api.dtos.UserDTOs;

import com.pina.mkt_api.entities.CatalogItem;
import com.pina.mkt_api.entities.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Resumo compacto do usuário para exibição em membros de card ou board")
public record UserSummaryDTO(

        @Schema(description = "ID do usuário", example = "1")
        Long id,

        @Schema(description = "Nome completo do usuário", example = "Maria Silva")
        String name,

        @Schema(description = "URL do avatar do usuário", example = "https://example.com/avatar.jpg")
        String avatarUrl,

        @Schema(description = "Cargo do usuário", example = "Desenvolvedor")
        String jobTitle,

        @Schema(description = "Data da última troca de foto. Nulo quando o usuário não tem foto (GET /api/users/{id}/photo).")
        LocalDateTime photoUpdatedAt
) {
    // Retorna null quando não há usuário (ex.: atividade sem autor identificado).
    public static UserSummaryDTO from(User user) {
        if (user == null) return null;
        return new UserSummaryDTO(user.getId(), user.getName(), user.getAvatarUrl(), CatalogItem.nameOf(user.getJobTitle()), user.getPhotoUpdatedAt());
    }
}
