package com.pina.mkt_api.dtos.CatalogDTOs;

import com.pina.mkt_api.entities.CatalogItem;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cargo, senioridade ou setor")
public record CatalogItemResponseDTO(

        @Schema(description = "ID do item", example = "1")
        Long id,

        @Schema(description = "Nome do item", example = "Pleno")
        String name,

        @Schema(description = "Inativo não aparece para ser escolhido, mas quem já o tem continua com ele", example = "true")
        Boolean active
) {
    public static CatalogItemResponseDTO from(CatalogItem item) {
        return new CatalogItemResponseDTO(item.getId(), item.getName(), item.getActive());
    }
}
