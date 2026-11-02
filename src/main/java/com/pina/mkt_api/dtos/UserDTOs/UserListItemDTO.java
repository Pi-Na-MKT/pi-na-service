package com.pina.mkt_api.dtos.UserDTOs;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static com.pina.mkt_api.entities.CatalogItem.idOf;
import static com.pina.mkt_api.entities.CatalogItem.nameOf;

@Schema(description = "Linha da listagem de usuários (GET /api/users)")
public record UserListItemDTO(

        @Schema(description = "ID do usuário", example = "1")
        Long id,

        @Schema(description = "Nome completo", example = "Maria Silva")
        String name,

        @Schema(description = "E-mail", example = "maria@email.com")
        String email,

        @Schema(description = "URL antiga do avatar")
        String avatarUrl,

        @Schema(description = "Data da última troca de foto. Nulo quando o usuário não tem foto.")
        LocalDateTime photoUpdatedAt,

        @Schema(description = "Cargo", example = "Analista de Projetos")
        String jobTitle,

        @Schema(description = "ID da senioridade (o front usa para escolher a cor do selo)", example = "2")
        Long seniorityId,

        @Schema(description = "Senioridade", example = "Pleno")
        String seniority,

        @Schema(description = "Setor", example = "Marketing")
        String sector,

        @Schema(description = "Perfil de acesso: ADMIN, MANAGER ou USER", example = "USER")
        String role,

        @Schema(description = "false quando o usuário foi desativado")
        Boolean active,

        @Schema(description = "Empresas cujo board o usuário integra, em ordem alfabética")
        List<CompanyRef> companies
) {
    @Schema(description = "Empresa resumida")
    public record CompanyRef(Long id, String name) {}

    public static UserListItemDTO from(User user) {
        List<CompanyRef> companies = user.getBoards() == null ? List.of() : user.getBoards().stream()
                .map(Board::getCompany)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparing(Company::getName, String.CASE_INSENSITIVE_ORDER))
                .map(c -> new CompanyRef(c.getId(), c.getName()))
                .toList();

        return new UserListItemDTO(
                user.getId(), user.getName(), user.getEmail(), user.getAvatarUrl(), user.getPhotoUpdatedAt(),
                nameOf(user.getJobTitle()), idOf(user.getSeniority()), nameOf(user.getSeniority()),
                nameOf(user.getSector()),
                user.getRole() != null ? user.getRole().getName() : null,
                user.getActive(),
                companies
        );
    }
}
