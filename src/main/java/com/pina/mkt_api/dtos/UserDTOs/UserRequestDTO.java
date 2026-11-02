package com.pina.mkt_api.dtos.UserDTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record UserRequestDTO(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100)
        @Schema(description = "Nome completo do usuário", example = "Maria Silva")
        String name,

        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 150)
        @Schema(description = "E-mail corporativo", example = "maria.silva@email.com")
        String email,

        @NotBlank(message = "Senha é obrigatória")
        @Size(min = 6, max = 255)
        @Schema(description = "Senha de acesso", example = "Senha@123")
        String password,

        @Size(max = 20)
        @Schema(description = "Telefone de contato", example = "11 99999-9999")
        String phone,

        @Schema(description = "Campo ignorado no auto-registro (o papel é sempre USER). Para definição administrativa de papel, utilize roleId.", example = "user")
        String role,

        @Schema(description = "ID do perfil (uso administrativo)", example = "2")
        Long roleId,

        @Schema(description = "Responsabilidades principais", example = "Gerenciar campanhas")
        String responsibility,

        @Size(max = 500)
        @Schema(description = "Biografia curta", example = "Especialista em marketing")
        String bio,

        @Size(max = 255)
        @Schema(description = "LinkedIn", example = "linkedin.com/in/maria")
        String linkedin
) {
}
