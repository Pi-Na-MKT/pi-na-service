package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.UserDTOs.RoleResponseDTO;
import com.pina.mkt_api.repositories.RoleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "1.2 - Perfis de acesso", description = "Papéis que podem ser dados aos usuários")
public class RoleController {

    private final RoleRepository roleRepository;

    public RoleController(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Listar perfis de acesso",
            description = "Perfis que podem ser escolhidos ao alterar o papel de um usuário (PATCH /api/users/{id}/role). Requer ADMIN.")
    public ResponseEntity<List<RoleResponseDTO>> list() {
        return ResponseEntity.ok(roleRepository.findAll(Sort.by("id")).stream().map(RoleResponseDTO::from).toList());
    }
}
