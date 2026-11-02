package com.pina.mkt_api.dtos.UserDTOs;

import com.pina.mkt_api.entities.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Perfil de acesso (papel) que pode ser dado a um usuário")
public record RoleResponseDTO(

        @Schema(description = "ID do perfil, usado em PATCH /api/users/{id}/role", example = "3")
        Long id,

        @Schema(description = "Nome do perfil, o mesmo que aparece no campo \"role\" do usuário", example = "USER")
        String name,

        @Schema(description = "Descrição do perfil", example = "Usuário padrão")
        String description
) {
    public static RoleResponseDTO from(Role role) {
        return new RoleResponseDTO(role.getId(), role.getName(), role.getDescription());
    }
}
