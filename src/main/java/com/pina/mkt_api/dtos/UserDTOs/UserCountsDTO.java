package com.pina.mkt_api.dtos.UserDTOs;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Totais de usuários para os indicadores da tela, sem busca nem filtro")
public record UserCountsDTO(

        @Schema(description = "Todos os usuários (ADMIN inclui os inativos)", example = "8")
        long total,

        @Schema(description = "Usuários ativos", example = "6")
        long active
) {
}
