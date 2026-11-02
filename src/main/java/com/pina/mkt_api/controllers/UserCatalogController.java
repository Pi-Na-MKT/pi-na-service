package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.CatalogDTOs.CatalogItemRequestDTO;
import com.pina.mkt_api.dtos.CatalogDTOs.CatalogItemResponseDTO;
import com.pina.mkt_api.dtos.CatalogDTOs.CatalogItemStatusDTO;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.services.UserCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Cargos, senioridades e setores. {catalog} é "job-titles", "seniorities" ou "sectors".
// Qualquer usuário logado lê (os selects do perfil usam a lista); só o ADMIN altera.
@RestController
@RequestMapping("/api/user-catalogs/{catalog}")
@Tag(name = "1.1 - Cargos, senioridades e setores", description = "Cadastros usados no perfil dos usuários")
public class UserCatalogController {

    private final UserCatalogService service;

    public UserCatalogController(UserCatalogService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar", description = "Todos os itens, ativos e inativos, na ordem de criação.")
    public ResponseEntity<List<CatalogItemResponseDTO>> list(
            @Parameter(description = "job-titles, seniorities ou sectors") @PathVariable String catalog) {
        return ResponseEntity.ok(service.findAll(UserCatalog.fromPath(catalog)).stream()
                .map(CatalogItemResponseDTO::from).toList());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Criar", description = "Cria um item ativo. O nome não pode repetir (sem diferenciar maiúsculas). Requer ADMIN.")
    public ResponseEntity<CatalogItemResponseDTO> create(
            @PathVariable String catalog, @Valid @RequestBody CatalogItemRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CatalogItemResponseDTO.from(service.create(UserCatalog.fromPath(catalog), dto.name())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Renomear", description = "O novo nome aparece para todos os usuários que têm o item. Requer ADMIN.")
    public ResponseEntity<CatalogItemResponseDTO> rename(
            @PathVariable String catalog, @PathVariable Long id, @Valid @RequestBody CatalogItemRequestDTO dto) {
        return ResponseEntity.ok(CatalogItemResponseDTO.from(service.rename(UserCatalog.fromPath(catalog), id, dto.name())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Ativar ou desativar", description = "Inativo não pode ser escolhido; quem já tem o item continua com ele. Requer ADMIN.")
    public ResponseEntity<CatalogItemResponseDTO> setStatus(
            @PathVariable String catalog, @PathVariable Long id, @Valid @RequestBody CatalogItemStatusDTO dto) {
        return ResponseEntity.ok(CatalogItemResponseDTO.from(service.setActive(UserCatalog.fromPath(catalog), id, dto.active())));
    }
}
