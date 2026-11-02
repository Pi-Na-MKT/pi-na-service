package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.CompanyDTOs.CompanyRequestDTO;
import com.pina.mkt_api.dtos.CompanyDTOs.CompanyResponseDTO;
import com.pina.mkt_api.dtos.CompanyDTOs.CompanyStatusDTO;
import com.pina.mkt_api.dtos.CompanyDTOs.CompanyUpdateDTO;
import com.pina.mkt_api.dtos.PageResponseDTO;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.CompanyLogo;
import com.pina.mkt_api.services.CompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/companies")
@Tag(name = "2 - Companies", description = "Gerenciamento de empresas clientes")
public class CompanyController {

    private final CompanyService service;

    public CompanyController(CompanyService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Criar empresa", description = "Cadastra uma nova empresa. Requer papel ADMIN.")
    public ResponseEntity<CompanyResponseDTO> create(@Valid @RequestBody CompanyRequestDTO requestDTO) {
        Company savedCompany = service.create(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(savedCompany));
    }

    @GetMapping
    @Operation(summary = "Listar empresas (paginado)",
            description = "Ordenado por nome. ADMIN vê todas. Outros veem apenas empresas com boards de que participam.")
    public ResponseEntity<PageResponseDTO<CompanyResponseDTO>> getAll(
            @Parameter(description = "Número da página, começando em 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Itens por página (de 1 a 50)") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filtra pelo nome da empresa") @RequestParam(required = false) String search,
            @Parameter(description = "Inclui as desativadas (só para ADMIN)") @RequestParam(defaultValue = "false") boolean includeInactive) {
        Page<Company> companies = service.findAll(search, includeInactive, page, size);
        return ResponseEntity.ok(PageResponseDTO.from(companies, this::toDTO));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Ativar ou desativar empresa",
            description = "Empresa inativa some das listas (só o ADMIN a vê, com includeInactive). Nada é apagado. Requer ADMIN.")
    public ResponseEntity<CompanyResponseDTO> setStatus(@PathVariable Long id, @Valid @RequestBody CompanyStatusDTO dto) {
        return ResponseEntity.ok(toDTO(service.setActive(id, dto.active())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar empresa por ID", description = "Retorna os detalhes de uma empresa específica")
    public ResponseEntity<CompanyResponseDTO> getById(@PathVariable Long id) {
        Company company = service.findById(id);
        return ResponseEntity.ok(toDTO(company));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Atualizar empresa", description = "Atualiza os dados de uma empresa. Requer papel ADMIN ou GESTOR.")
    public ResponseEntity<CompanyResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody CompanyUpdateDTO updateDTO) {
        Company updatedCompany = service.update(id, updateDTO);
        return ResponseEntity.ok(toDTO(updatedCompany));
    }

    @PostMapping("/{id}/calendar")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Vincular Google Calendar", description = "Cria um calendário no Google Calendar para a empresa.")
    public ResponseEntity<CompanyResponseDTO> linkCalendar(@PathVariable Long id) {
        Company company = service.linkGoogleCalendar(id);
        return ResponseEntity.ok(toDTO(company));
    }

    @PostMapping(value = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Enviar logo", description = "Envia ou troca a logo da empresa. PNG, JPG ou WEBP até 2 MB. Requer papel ADMIN ou GESTOR.")
    public ResponseEntity<CompanyResponseDTO> uploadLogo(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(toDTO(service.uploadLogo(id, file)));
    }

    // Exige login, como o resto da API: o front busca a imagem pelo axios (com o token)
    // e a exibe a partir de um blob.
    @GetMapping("/{id}/logo")
    @Operation(summary = "Baixar logo", description = "Retorna a imagem da logo da empresa.")
    public ResponseEntity<byte[]> getLogo(@PathVariable Long id) {
        CompanyLogo logo = service.findLogo(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.getContentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
                .body(logo.getFileData());
    }

    @DeleteMapping("/{id}/logo")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Remover logo", description = "Remove a logo da empresa. Requer papel ADMIN ou GESTOR.")
    public ResponseEntity<CompanyResponseDTO> deleteLogo(@PathVariable Long id) {
        return ResponseEntity.ok(toDTO(service.deleteLogo(id)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Excluir empresa", description = "Remove uma empresa. Requer papel ADMIN.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private CompanyResponseDTO toDTO(Company company) {
        return new CompanyResponseDTO(
                company.getId(),
                company.getName(),
                company.getSlug(),
                company.getIsActive(),
                company.getGoogleCalendarId(),
                company.getCreatedAt(),
                company.getUpdatedAt(),
                company.getColor(),
                company.getDescription(),
                company.getSegment(),
                company.getContactName(),
                company.getContactEmail(),
                company.getContactPhone(),
                company.getWebsite(),
                company.getInstagram(),
                company.getLinkedin(),
                company.getLogoUpdatedAt()
        );
    }
}
