package com.pina.mkt_api.dtos.CompanyDTOs;

import com.pina.mkt_api.enums.TagColor;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record CompanyResponseDTO(
        @Schema(description = "ID da empresa", example = "1")
        Long id,

        @Schema(description = "Nome fantasia ou razão social", example = "PiNa Tech")
        String name,

        @Schema(description = "Slug de URL da empresa", example = "pina-tech")
        String slug,

        @Schema(description = "Status de atividade da empresa", example = "true")
        Boolean active,

        @Schema(description = "ID do calendário no Google Calendar (null se não vinculado)")
        String googleCalendarId,

        @Schema(description = "Data de registro no sistema")
        LocalDateTime createdAt,

        @Schema(description = "Data da última atualização")
        LocalDateTime updatedAt,

        @Schema(description = "Cor da empresa (null quando não escolhida)", example = "BLUE")
        TagColor color,

        @Schema(description = "Descrição da empresa")
        String description,

        @Schema(description = "Ramo de atuação", example = "Saúde")
        String segment,

        @Schema(description = "Nome do contato principal")
        String contactName,

        @Schema(description = "E-mail do contato principal")
        String contactEmail,

        @Schema(description = "Telefone do contato principal")
        String contactPhone,

        @Schema(description = "Site da empresa")
        String website,

        @Schema(description = "Perfil do Instagram")
        String instagram,

        @Schema(description = "Página do LinkedIn")
        String linkedin,

        @Schema(description = "Quando a logo foi enviada (null se a empresa não tem logo). "
                + "Use para buscar GET /api/companies/{id}/logo e evitar cache de uma logo antiga.")
        LocalDateTime logoUpdatedAt
) {
}
