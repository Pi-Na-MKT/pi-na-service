package com.pina.mkt_api.dtos.TagDTOs;

import com.pina.mkt_api.enums.TagColor;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criar ou editar uma tag do board")
public record TagRequestDTO(

        @NotBlank(message = "Nome da tag é obrigatório")
        @Size(max = 30, message = "Nome da tag deve ter no máximo 30 caracteres")
        @Schema(description = "Nome da tag", example = "Campanha")
        String name,

        @NotNull(message = "Cor da tag é obrigatória")
        @Schema(description = "Cor da paleta fixa", example = "PURPLE")
        TagColor color
) {
}
