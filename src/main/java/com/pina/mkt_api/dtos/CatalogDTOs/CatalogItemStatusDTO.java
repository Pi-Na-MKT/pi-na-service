package com.pina.mkt_api.dtos.CatalogDTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Ativa ou desativa um cargo, senioridade ou setor")
public record CatalogItemStatusDTO(

        @NotNull(message = "Informe se o item fica ativo")
        @Schema(description = "true para ativar, false para desativar", example = "false")
        Boolean active
) {
}
