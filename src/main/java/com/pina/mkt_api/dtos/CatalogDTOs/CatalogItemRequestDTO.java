package com.pina.mkt_api.dtos.CatalogDTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criar ou renomear um cargo, senioridade ou setor")
public record CatalogItemRequestDTO(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        @Schema(description = "Nome do item", example = "Analista de Projetos")
        String name
) {
}
