package com.pina.mkt_api.dtos.CommentDTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Texto de um comentário do card")
public record CommentRequestDTO(

        @NotBlank(message = "O comentário não pode ficar vazio")
        @Size(max = 2000, message = "Comentário deve ter no máximo 2000 caracteres")
        @Schema(description = "Texto do comentário", example = "Já adicionei as novas artes no drive.")
        String content
) {
}
