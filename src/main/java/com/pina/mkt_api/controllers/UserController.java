package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.PageResponseDTO;
import com.pina.mkt_api.dtos.UserDTOs.*;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.entities.UserPhoto;
import com.pina.mkt_api.security.JwtUtil;
import com.pina.mkt_api.security.SecurityUtils;
import com.pina.mkt_api.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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
@RequestMapping("/api/users")
@Tag(name = "1 - Users", description = "Gerenciamento de usuários e autenticação")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final SecurityUtils securityUtils;

    public UserController(UserService userService, JwtUtil jwtUtil, SecurityUtils securityUtils) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    @Operation(summary = "Listar usuários (paginado)",
            description = "Ordenado por nome. ADMIN vê todos. Outros veem apenas membros ativos de boards compartilhados.")
    public ResponseEntity<PageResponseDTO<UserListItemDTO>> getAll(
            @Parameter(description = "Número da página, começando em 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Itens por página (de 1 a 50)") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filtra por nome, e-mail ou cargo") @RequestParam(required = false) String search,
            @Parameter(description = "Só usuários do board desta empresa") @RequestParam(required = false) Long companyId,
            @Parameter(description = "Inclui os desativados (só para ADMIN)") @RequestParam(defaultValue = "false") boolean includeInactive) {
        Page<User> users = userService.findAllUsers(search, companyId, includeInactive, page, size);
        return ResponseEntity.ok(PageResponseDTO.from(users, UserListItemDTO::from));
    }

    @GetMapping("/counts")
    @Operation(summary = "Totais de usuários", description = "Total e ativos, sem busca nem filtro. ADMIN inclui os desativados no total.")
    public ResponseEntity<UserCountsDTO> getCounts() {
        return ResponseEntity.ok(userService.countUsers());
    }

    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Reativar usuário", description = "Libera de novo o acesso de um usuário desativado. Requer ADMIN ou GESTOR.")
    public ResponseEntity<UserResponseDTO> reactivate(@PathVariable Long id) {
        return ResponseEntity.ok(toDTO(userService.reactivateUser(id)));
    }

    @GetMapping("/me")
    @Operation(summary = "Meu perfil", description = "Retorna o perfil completo do usuário autenticado")
    public ResponseEntity<UserResponseDTO> getMe() {
        User user = userService.findMe(securityUtils.getAuthenticatedEmail());
        return ResponseEntity.ok(toDTO(user));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuário por ID", description = "Retorna perfil completo. Requer ADMIN, GESTOR ou próprio usuário.")
    public ResponseEntity<UserResponseDTO> getById(@PathVariable Long id) {
        User user = userService.findById(id);
        return ResponseEntity.ok(toDTO(user));
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Registrar usuário", description = "Auto-cadastro com papel padrão USER")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody UserRequestDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(userService.register(requestDTO)));
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Registrar usuário com foto",
            description = "Auto-cadastro com papel padrão USER. Parte \"data\" (JSON) e parte \"photo\" opcional: JPG ou PNG até 2 MB.")
    public ResponseEntity<UserResponseDTO> registerWithPhoto(
            @Valid @RequestPart("data") UserRequestDTO requestDTO,
            @RequestPart(value = "photo", required = false) MultipartFile photo) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(userService.register(requestDTO, photo)));
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Baixar foto", description = "Retorna a foto de perfil. ADMIN/GESTOR, o próprio usuário ou membros de um board em comum.")
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long id) {
        UserPhoto photo = userService.findPhoto(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
                .body(photo.getFileData());
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER') or @userService.isOwnProfile(#id, authentication.name)")
    @Operation(summary = "Enviar foto", description = "Envia ou troca a foto de perfil. JPG ou PNG até 2 MB. Próprio usuário ou ADMIN/GESTOR.")
    public ResponseEntity<UserResponseDTO> uploadPhoto(
            @PathVariable Long id,
            @RequestParam("photo") MultipartFile photo) throws IOException {
        return ResponseEntity.ok(toDTO(userService.uploadPhoto(id, photo)));
    }

    @DeleteMapping("/{id}/photo")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER') or @userService.isOwnProfile(#id, authentication.name)")
    @Operation(summary = "Remover foto", description = "Remove a foto de perfil. Próprio usuário ou ADMIN/GESTOR.")
    public ResponseEntity<UserResponseDTO> deletePhoto(@PathVariable Long id) {
        return ResponseEntity.ok(toDTO(userService.deletePhoto(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Criar usuário (admin)", description = "Cria usuário com papel definido. Requer ADMIN ou GESTOR.")
    public ResponseEntity<UserResponseDTO> create(@Valid @RequestBody UserRequestDTO requestDTO) {
        User user = new User();
        user.setName(requestDTO.name());
        user.setEmail(requestDTO.email());
        user.setPassword(requestDTO.password());
        user.setPhone(requestDTO.phone());
        user.setResponsibility(requestDTO.responsibility());
        user.setBio(requestDTO.bio());
        user.setLinkedin(requestDTO.linkedin());

        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(userService.createUser(user, requestDTO.roleId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER') or @userService.isOwnProfile(#id, authentication.name)")
    @Operation(summary = "Atualizar usuário", description = "Atualiza perfil. Próprio usuário ou ADMIN/GESTOR.")
    public ResponseEntity<UserResponseDTO> update(@PathVariable Long id, @Valid @RequestBody UserUpdateDTO updateData) {
        return ResponseEntity.ok(toDTO(userService.updateUser(id, updateData)));
    }

    @PatchMapping("/me/password")
    @Operation(summary = "Trocar senha", description = "Troca a senha do próprio usuário autenticado")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody PasswordChangeDTO dto) {
        userService.changePassword(securityUtils.getAuthenticatedEmail(), dto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Alterar papel do usuário", description = "Altera o papel de um usuário. Requer ADMIN.")
    public ResponseEntity<UserResponseDTO> changeRole(
            @PathVariable Long id,
            @Parameter(description = "ID do novo papel") @RequestParam Long roleId) {
        return ResponseEntity.ok(toDTO(userService.changeRole(id, roleId)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_MANAGER')")
    @Operation(summary = "Excluir usuário (Soft Delete)", description = "Desativa o usuário e remove de boards e cards. Requer ADMIN ou GESTOR.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Autentica o usuário e retorna um token JWT")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginData, HttpServletRequest request) {
        User user = userService.login(loginData.email(), loginData.password(), request.getRemoteAddr());
        String role = user.getRole() != null ? user.getRole().getAccessKey() : "ROLE_USER";
        String token = jwtUtil.generateToken(user.getEmail(), role);

        return ResponseEntity.ok(new LoginResponseDTO(
                token, user.getId(), user.getName(),
                user.getRole() != null ? user.getRole().getName() : null
        ));
    }

    private UserResponseDTO toDTO(User user) {
        return UserResponseDTO.from(user);
    }
}
