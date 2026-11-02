package com.pina.mkt_api.dtos.CompanyDTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Ativa ou desativa uma empresa")
public record CompanyStatusDTO(

        @NotNull(message = "Informe se a empresa fica ativa")
        @Schema(description = "true para reativar, false para desativar", example = "false")
        Boolean active
) {
}
