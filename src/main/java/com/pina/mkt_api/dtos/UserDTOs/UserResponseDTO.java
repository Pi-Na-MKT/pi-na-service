package com.pina.mkt_api.dtos.UserDTOs;

import com.pina.mkt_api.entities.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

import static com.pina.mkt_api.entities.CatalogItem.idOf;
import static com.pina.mkt_api.entities.CatalogItem.nameOf;

public record UserResponseDTO(

        @Schema(description = "ID do usuário")
        Long id,

        @Schema(description = "Nome")
        String name,

        @Schema(description = "Email")
        String email,

        @Schema(description = "Telefone")
        String phone,

        @Schema(description = "ID do cargo")
        Long jobTitleId,

        @Schema(description = "Cargo")
        String jobTitle,

        @Schema(description = "ID da senioridade")
        Long seniorityId,

        @Schema(description = "Senioridade")
        String seniority,

        @Schema(description = "ID do setor")
        Long sectorId,

        @Schema(description = "Setor")
        String sector,

        @Schema(description = "Perfil de acesso")
        String role,

        @Schema(description = "false quando o usuário foi desativado")
        Boolean active,

        @Schema(description = "Avatar")
        String avatarUrl,

        @Schema(description = "Bio")
        String bio,

        @Schema(description = "Responsabilidade")
        String responsibility,

        @Schema(description = "LinkedIn")
        String linkedin,

        @Schema(description = "Data da última troca de foto. Nulo quando o usuário não tem foto (GET /api/users/{id}/photo).")
        LocalDateTime photoUpdatedAt
) {
    public static UserResponseDTO from(User user) {
        return new UserResponseDTO(
                user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                idOf(user.getJobTitle()), nameOf(user.getJobTitle()),
                idOf(user.getSeniority()), nameOf(user.getSeniority()),
                idOf(user.getSector()), nameOf(user.getSector()),
                user.getRole() != null ? user.getRole().getName() : null,
                user.getActive(),
                user.getAvatarUrl(), user.getBio(), user.getResponsibility(), user.getLinkedin(),
                user.getPhotoUpdatedAt()
        );
    }
}
