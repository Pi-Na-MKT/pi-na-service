package com.pina.mkt_api.services;

import com.pina.mkt_api.dtos.UserDTOs.PasswordChangeDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserCountsDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserRequestDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserUpdateDTO;
import com.pina.mkt_api.entities.Role;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.entities.UserPhoto;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ForbiddenException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.CardRepository;
import com.pina.mkt_api.repositories.RoleRepository;
import com.pina.mkt_api.repositories.UserPhotoRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import com.pina.mkt_api.utils.PaginationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos.";
    private static final long MAX_PHOTO_BYTES = 2L * 1024 * 1024; // 2MB
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BoardRepository boardRepository;
    private final CardRepository cardRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final UserPhotoRepository photoRepository;
    private final UserCatalogService catalogService;
    private final LoginAttemptService loginAttempts;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       BoardRepository boardRepository, CardRepository cardRepository,
                       PasswordEncoder passwordEncoder, SecurityUtils securityUtils,
                       UserPhotoRepository photoRepository, UserCatalogService catalogService,
                       LoginAttemptService loginAttempts) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.boardRepository = boardRepository;
        this.cardRepository = cardRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityUtils = securityUtils;
        this.photoRepository = photoRepository;
        this.catalogService = catalogService;
        this.loginAttempts = loginAttempts;
    }

    // companyId null = todas as empresas. Só o ADMIN vê inativos (includeInactive);
    // os demais veem apenas os usuários ativos dos boards de que participam.
    public Page<User> findAllUsers(String search, Long companyId, boolean includeInactive, int page, int size) {
        Pageable pageable = PaginationUtils.pageRequest(page, size, Sort.by("name", "id"));
        String term = PaginationUtils.normalizeSearch(search);

        if (securityUtils.isAdmin()) {
            return userRepository.search(term, companyId, includeInactive, pageable);
        }
        return userRepository.searchMembersInSharedBoards(securityUtils.getAuthenticatedEmail(), term, companyId, pageable);
    }

    // Totais dos indicadores da tela, sem busca nem filtro. Para quem não é ADMIN,
    // os dois números são os usuários ativos que ele enxerga.
    public UserCountsDTO countUsers() {
        if (securityUtils.isAdmin()) {
            return new UserCountsDTO(userRepository.count(), userRepository.countByIsActiveTrue());
        }
        long visible = userRepository.countMembersInSharedBoards(securityUtils.getAuthenticatedEmail());
        return new UserCountsDTO(visible, visible);
    }

    public User findById(Long id) {
        User user = userRepository.findById(id)
                .filter(User::getActive)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        if (!securityUtils.isAdminOrManager() && !isOwnProfile(id, securityUtils.getAuthenticatedEmail())) {
            throw new ResourceNotFoundException("Usuário não encontrado");
        }

        return user;
    }

    public User findMe(String email) {
        return userRepository.findByEmail(email)
                .filter(User::getActive)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }

    public User register(UserRequestDTO request) {
        String email = normalizeEmail(request.email());
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BusinessRuleException("Este e-mail já está em uso.");
        }

        User user = new User();
        user.setName(request.name());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone());
        user.setResponsibility(request.responsibility());
        user.setBio(request.bio());
        user.setLinkedin(request.linkedin());

        // Auto-registro sempre recebe o papel padrão USER. O papel não pode ser
        // definido pelo cliente, evitando escalação de privilégio (OWASP A01).
        Role role = roleRepository.findByName("USER")
                .orElseThrow(() -> new RuntimeException("Cadastre a role USER no banco"));

        user.setRole(role);
        return userRepository.save(user);
    }

    // Cadastro com foto opcional. A foto é conferida antes de criar o usuário, para que
    // uma imagem inválida não deixe uma conta criada pela metade.
    @Transactional
    public User register(UserRequestDTO request, MultipartFile photo) throws IOException {
        if (photo == null || photo.isEmpty()) {
            return register(request);
        }
        byte[] data = readValidPhoto(photo);
        return savePhoto(register(request), data);
    }

    // Envia ou troca a foto de um usuário já cadastrado. findById aplica o mesmo acesso
    // da edição do perfil: ADMIN/GESTOR ou o próprio usuário.
    @Transactional
    public User uploadPhoto(Long id, MultipartFile photo) throws IOException {
        User user = findById(id);
        return savePhoto(user, readValidPhoto(photo));
    }

    @Transactional
    public User deletePhoto(Long id) {
        User user = findById(id);
        photoRepository.deleteByUserId(id);
        user.setPhotoUpdatedAt(null);
        return userRepository.save(user);
    }

    // Confere tamanho e formato e devolve o conteúdo da imagem.
    private byte[] readValidPhoto(MultipartFile photo) throws IOException {
        if (photo == null || photo.isEmpty()) {
            throw new BusinessRuleException("Selecione uma imagem para a foto.");
        }
        if (photo.getSize() > MAX_PHOTO_BYTES) {
            throw new BusinessRuleException("A foto deve ter no máximo 2 MB.");
        }
        byte[] data = photo.getBytes();
        if (photoType(data) == null) {
            throw new BusinessRuleException("Formato de imagem não permitido. Use JPG ou PNG.");
        }
        return data;
    }

    // O tipo é conferido pelo conteúdo do arquivo, não pelo tipo informado pelo navegador.
    // Retorna null para formatos que não sejam JPG ou PNG.
    private static String photoType(byte[] data) {
        String type = CompanyService.detectImageType(data);
        return "image/png".equals(type) || "image/jpeg".equals(type) ? type : null;
    }

    // Grava a foto (substituindo a anterior, se houver) e marca a data para o front buscar a nova versão.
    private User savePhoto(User user, byte[] data) {
        UserPhoto userPhoto = photoRepository.findByUserId(user.getId()).orElseGet(UserPhoto::new);
        userPhoto.setUser(user);
        userPhoto.setFileData(data);
        userPhoto.setContentType(photoType(data));
        photoRepository.save(userPhoto);

        user.setPhotoUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    // Ver a foto: ADMIN/GESTOR, o próprio usuário ou quem participa de um board com ele.
    // Para os demais, responde como se a foto não existisse.
    public UserPhoto findPhoto(Long id) {
        String email = securityUtils.getAuthenticatedEmail();
        boolean canView = securityUtils.isAdminOrManager()
                || isOwnProfile(id, email)
                || userRepository.sharesBoardWith(email, id);
        if (!canView) {
            throw new ResourceNotFoundException("Este usuário não tem foto");
        }
        return photoRepository.findByUserId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Este usuário não tem foto"));
    }

    public User createUser(User user, Long roleId) {
        user.setEmail(normalizeEmail(user.getEmail()));
        if (userRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new BusinessRuleException("Email já está em uso.");
        }

        if (roleId == null) {
            throw new BusinessRuleException("O ID do perfil (Role) é obrigatório para criação administrativa.");
        }

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil não encontrado com o ID fornecido."));

        // Só o ADMIN cria contas com papel acima de USER, evitando escalação de privilégio (OWASP A01).
        if (!"USER".equals(role.getName()) && !securityUtils.isAdmin()) {
            throw new ForbiddenException("Só um administrador pode criar usuários com este perfil.");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole(role);
        user.setActive(true);
        return userRepository.save(user);
    }

    public User updateUser(Long id, UserUpdateDTO dto) {
        User user = findById(id);

        if (dto.name() != null) user.setName(dto.name());
        if (dto.phone() != null) user.setPhone(dto.phone());
        if (dto.bio() != null) user.setBio(dto.bio());
        if (dto.responsibility() != null) user.setResponsibility(dto.responsibility());
        if (dto.linkedin() != null) user.setLinkedin(dto.linkedin());
        if (dto.avatarUrl() != null) user.setAvatarUrl(dto.avatarUrl());

        // Cargo, senioridade e setor são definidos por ADMIN/GESTOR; na edição do próprio
        // perfil por outro papel, esses campos são ignorados. Para eles, null remove o vínculo.
        if (securityUtils.isAdminOrManager()) {
            user.setJobTitle(catalogService.resolveForUser(UserCatalog.JOB_TITLE, dto.jobTitleId(), user.getJobTitle()));
            user.setSeniority(catalogService.resolveForUser(UserCatalog.SENIORITY, dto.seniorityId(), user.getSeniority()));
            user.setSector(catalogService.resolveForUser(UserCatalog.SECTOR, dto.sectorId(), user.getSector()));
        }

        return userRepository.save(user);
    }

    // Volta a liberar o acesso de um usuário desativado. Ele não volta aos boards
    // de que foi removido ao ser desativado: o acesso às empresas é refeito no perfil.
    public User reactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        ensureCanManage(user);
        user.setActive(true);
        return userRepository.save(user);
    }

    public void changePassword(String email, PasswordChangeDTO dto) {
        User user = userRepository.findByEmail(email)
                .filter(User::getActive)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        if (!passwordEncoder.matches(dto.currentPassword(), user.getPassword())) {
            throw new BusinessRuleException("Senha atual incorreta.");
        }

        user.setPassword(passwordEncoder.encode(dto.newPassword()));
        userRepository.save(user);
    }

    public User changeRole(Long id, Long roleId) {
        User user = userRepository.findById(id)
                .filter(User::getActive)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        // Sem esta trava, o admin poderia se rebaixar e o sistema ficar sem administrador.
        // Ela também garante que sempre sobra um: para rebaixar outro admin, quem pede já é admin.
        if (user.getEmail().equalsIgnoreCase(securityUtils.getAuthenticatedEmail())) {
            throw new BusinessRuleException("Você não pode alterar o seu próprio perfil de acesso.");
        }
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil não encontrado com o ID: " + roleId));
        user.setRole(role);
        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        // Esta trava também garante que sempre sobra um administrador: para desativar um
        // admin, quem pede precisa ser outro admin (mesma lógica de changeRole).
        if (user.getEmail().equalsIgnoreCase(securityUtils.getAuthenticatedEmail())) {
            throw new BusinessRuleException("Você não pode desativar a sua própria conta.");
        }
        ensureCanManage(user);
        boardRepository.removeUserFromAllBoards(id);
        cardRepository.removeUserFromAllCards(id);
        user.setActive(false);
        userRepository.save(user);
    }

    // A conta de um administrador só pode ser desativada ou reativada por outro administrador.
    private void ensureCanManage(User target) {
        boolean targetIsAdmin = target.getRole() != null && "ADMIN".equals(target.getRole().getName());
        if (targetIsAdmin && !securityUtils.isAdmin()) {
            throw new ForbiddenException("Só um administrador pode alterar a conta de outro administrador.");
        }
    }

    // Busca pelo e-mail como foi digitado e depois em minúsculas: contas antigas que não puderam
    // ser normalizadas (ver normalizeStoredEmails) continuam entrando com o e-mail original.
    public User login(String email, String password, String clientIp) {
        String normalized = normalizeEmail(email);
        loginAttempts.ensureNotLocked(clientIp, normalized);

        User user = userRepository.findByEmail(email)
                .or(() -> userRepository.findByEmail(normalized))
                .filter(found -> passwordEncoder.matches(password, found.getPassword()))
                .orElse(null);

        if (user == null) {
            loginAttempts.registerFailure(clientIp, normalized);
            throw new BusinessRuleException(INVALID_CREDENTIALS);
        }

        if (!user.getActive()) {
            throw new BusinessRuleException("Usuário desativado.");
        }

        loginAttempts.reset(clientIp, normalized);
        return user;
    }

    // Passa para minúsculas os e-mails gravados antes da normalização. Se já existir outra conta
    // com o mesmo e-mail em minúsculas, mantém como está e avisa: juntar contas é decisão manual.
    @Transactional
    public void normalizeStoredEmails() {
        List<User> users = userRepository.findWithUppercaseEmail();
        for (User user : users) {
            String normalized = normalizeEmail(user.getEmail());
            if (userRepository.findByEmail(normalized).isPresent()) {
                log.warn("E-mail do usuário id={} não normalizado: já existe outra conta com o mesmo e-mail.", user.getId());
                continue;
            }
            user.setEmail(normalized);
            userRepository.save(user);
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isOwnProfile(Long id, String email) {
        return userRepository.findByEmail(email)
                .map(u -> u.getId().equals(id))
                .orElse(false);
    }
}
