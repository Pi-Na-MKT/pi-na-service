package com.pina.mkt_api.dtos.CompanyDTOs;

import com.pina.mkt_api.enums.TagColor;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Campos ausentes (null) não mudam. Nos campos de texto opcionais, texto vazio apaga o valor.
public record CompanyUpdateDTO(

        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        @Schema(description = "Novo nome da empresa", example = "Tech Solutions Brasil")
        String name,

        @Size(max = 100, message = "O slug deve ter no máximo 100 caracteres")
        @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug inválido. Use apenas letras minúsculas, números e hifens.")
        @Schema(description = "Novo slug/URL amigável", example = "tech-solutions-br")
        String slug,

        @Schema(description = "Novo status da empresa", example = "false")
        Boolean active,

        @Schema(description = "Cor da empresa, da mesma paleta das tags", example = "BLUE")
        TagColor color,

        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
        @Schema(description = "Descrição da empresa", example = "Rede de clínicas odontológicas em São Paulo")
        String description,

        @Size(max = 100, message = "O segmento deve ter no máximo 100 caracteres")
        @Schema(description = "Ramo de atuação", example = "Saúde")
        String segment,

        @Size(max = 100, message = "O nome do contato deve ter no máximo 100 caracteres")
        @Schema(description = "Nome do contato principal", example = "Marina Alves")
        String contactName,

        @Size(max = 150, message = "O e-mail do contato deve ter no máximo 150 caracteres")
        @Email(message = "E-mail do contato inválido")
        @Schema(description = "E-mail do contato principal", example = "marina@cliente.com")
        String contactEmail,

        @Size(max = 20, message = "O telefone do contato deve ter no máximo 20 caracteres")
        @Schema(description = "Telefone do contato principal", example = "(11) 98888-7777")
        String contactPhone,

        @Size(max = 255, message = "O site deve ter no máximo 255 caracteres")
        @Schema(description = "Site da empresa", example = "https://cliente.com")
        String website,

        @Size(max = 100, message = "O Instagram deve ter no máximo 100 caracteres")
        @Schema(description = "Perfil do Instagram", example = "@cliente")
        String instagram,

        @Size(max = 255, message = "O LinkedIn deve ter no máximo 255 caracteres")
        @Schema(description = "Página do LinkedIn", example = "https://linkedin.com/company/cliente")
        String linkedin
) {
}
