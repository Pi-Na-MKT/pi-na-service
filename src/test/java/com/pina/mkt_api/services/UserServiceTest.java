package com.pina.mkt_api.services;

import com.pina.mkt_api.dtos.UserDTOs.PasswordChangeDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserCountsDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserRequestDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserUpdateDTO;
import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Role;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.entities.UserPhoto;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.exceptions.AccountLockedException;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ForbiddenException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.CardRepository;
import com.pina.mkt_api.repositories.RoleRepository;
import com.pina.mkt_api.repositories.UserPhotoRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe UserService")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private BoardRepository boardRepository;
    @Mock
    private CardRepository cardRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private UserPhotoRepository photoRepository;
    @Mock
    private UserCatalogService catalogService;

    @Mock
    private LoginAttemptService loginAttempts;

    @InjectMocks
    private UserService userService;

    private User buildUser(Long id, String email, boolean active) {
        User user = new User();
        user.setId(id);
        user.setName("Teste");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setActive(active);
        return user;
    }

    @Nested
    @DisplayName("Testes do método register")
    class RegisterTests {

        @Test
        @DisplayName("Deve registrar usuário com sucesso")
        void deveRegistrarUsuarioComSucesso() {
            UserRequestDTO dto = new UserRequestDTO(
                    "Maria", "maria@email.com", "senha123",
                    null, "USER", null, null, null, null);

            Role role = new Role("USER", "ROLE_USER", "Usuário padrão");

            Mockito.when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findByName("USER")).thenReturn(Optional.of(role));
            Mockito.when(passwordEncoder.encode("senha123")).thenReturn("encoded");
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.register(dto);

            Assertions.assertNotNull(resultado);
            Assertions.assertEquals("maria@email.com", resultado.getEmail());
            Assertions.assertEquals("USER", resultado.getRole().getName());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException ao registrar e-mail duplicado")
        void deveLancarExcecaoEmailDuplicado() {
            UserRequestDTO dto = new UserRequestDTO(
                    "Maria", "maria@email.com", "senha123",
                    null, null, null, null, null, null);

            Mockito.when(userRepository.findByEmail("maria@email.com"))
                    .thenReturn(Optional.of(new User()));

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> userService.register(dto)
            );
            Assertions.assertEquals("Este e-mail já está em uso.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("Testes do cadastro com foto")
    class RegisterWithPhotoTests {

        private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

        private final UserRequestDTO dto = new UserRequestDTO(
                "Maria Souza", "maria@email.com", "senha123",
                null, null, null, null, null, null);

        private void prepararCadastroValido() {
            Mockito.when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findByName("USER")).thenReturn(Optional.of(new Role("USER", "ROLE_USER", "Usuário padrão")));
            Mockito.when(passwordEncoder.encode("senha123")).thenReturn("encoded");
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        }

        @Test
        @DisplayName("Deve salvar a foto e marcar a data da foto no usuário")
        void deveSalvarFoto() throws Exception {
            prepararCadastroValido();
            MockMultipartFile foto = new MockMultipartFile("photo", "foto.png", "image/png", PNG);

            User resultado = userService.register(dto, foto);

            ArgumentCaptor<UserPhoto> captor = ArgumentCaptor.forClass(UserPhoto.class);
            Mockito.verify(photoRepository).save(captor.capture());
            Assertions.assertEquals("image/png", captor.getValue().getContentType());
            Assertions.assertSame(resultado, captor.getValue().getUser());
            Assertions.assertNotNull(resultado.getPhotoUpdatedAt());
        }

        @Test
        @DisplayName("Sem foto, cadastra normalmente e não salva imagem")
        void deveCadastrarSemFoto() throws Exception {
            prepararCadastroValido();

            User resultado = userService.register(dto, null);

            Assertions.assertNull(resultado.getPhotoUpdatedAt());
            Mockito.verify(photoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Deve recusar formato que não seja JPG ou PNG sem criar o usuário")
        void deveRecusarFormatoInvalido() {
            MockMultipartFile gif = new MockMultipartFile("photo", "foto.png", "image/png", "GIF89a".getBytes());

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class, () -> userService.register(dto, gif));

            Assertions.assertEquals("Formato de imagem não permitido. Use JPG ou PNG.", exception.getMessage());
            Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Deve recusar foto maior que 2 MB sem criar o usuário")
        void deveRecusarFotoGrande() {
            MockMultipartFile grande = new MockMultipartFile("photo", "foto.png", "image/png", new byte[2 * 1024 * 1024 + 1]);

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class, () -> userService.register(dto, grande));

            Assertions.assertEquals("A foto deve ter no máximo 2 MB.", exception.getMessage());
            Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Testes do método findPhoto")
    class FindPhotoTests {

        @Test
        @DisplayName("Membro de um board em comum pode ver a foto")
        void membroDeBoardEmComumVeFoto() {
            UserPhoto foto = new UserPhoto();
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("eu@email.com");
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(userRepository.findByEmail("eu@email.com")).thenReturn(Optional.of(buildUser(1L, "eu@email.com", true)));
            Mockito.when(userRepository.sharesBoardWith("eu@email.com", 2L)).thenReturn(true);
            Mockito.when(photoRepository.findByUserId(2L)).thenReturn(Optional.of(foto));

            Assertions.assertSame(foto, userService.findPhoto(2L));
        }

        @Test
        @DisplayName("Quem não divide board com o usuário recebe 'não encontrado'")
        void semBoardEmComumNaoVeFoto() {
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("eu@email.com");
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(userRepository.findByEmail("eu@email.com")).thenReturn(Optional.of(buildUser(1L, "eu@email.com", true)));
            Mockito.when(userRepository.sharesBoardWith("eu@email.com", 2L)).thenReturn(false);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.findPhoto(2L));
            Mockito.verify(photoRepository, Mockito.never()).findByUserId(Mockito.any());
        }

        @Test
        @DisplayName("Usuário sem foto recebe 'não encontrado'")
        void usuarioSemFoto() {
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(true);
            Mockito.when(photoRepository.findByUserId(2L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.findPhoto(2L));
        }
    }

    @Nested
    @DisplayName("Testes de envio e remoção da foto")
    class UploadDeletePhotoTests {

        private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0};

        private User usuarioComAcesso() {
            User usuario = buildUser(2L, "bruno@email.com", true);
            Mockito.when(userRepository.findById(2L)).thenReturn(Optional.of(usuario));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(true);
            return usuario;
        }

        @Test
        @DisplayName("Troca a foto existente e atualiza a data da foto")
        void deveTrocarFotoExistente() throws Exception {
            usuarioComAcesso();
            UserPhoto antiga = new UserPhoto();
            antiga.setContentType("image/png");
            Mockito.when(photoRepository.findByUserId(2L)).thenReturn(Optional.of(antiga));
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.uploadPhoto(2L, new MockMultipartFile("photo", "foto.jpg", "image/jpeg", JPG));

            Mockito.verify(photoRepository).save(antiga);
            Assertions.assertEquals("image/jpeg", antiga.getContentType());
            Assertions.assertArrayEquals(JPG, antiga.getFileData());
            Assertions.assertNotNull(resultado.getPhotoUpdatedAt());
        }

        @Test
        @DisplayName("Recusa formato inválido sem alterar a foto")
        void deveRecusarFormatoInvalido() {
            usuarioComAcesso();
            MockMultipartFile gif = new MockMultipartFile("photo", "foto.gif", "image/gif", "GIF89a".getBytes());

            Assertions.assertThrows(BusinessRuleException.class, () -> userService.uploadPhoto(2L, gif));
            Mockito.verify(photoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Usuário sem acesso ao perfil não troca a foto")
        void semAcessoNaoTrocaFoto() {
            Mockito.when(userRepository.findById(2L)).thenReturn(Optional.of(buildUser(2L, "bruno@email.com", true)));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("eu@email.com");
            Mockito.when(userRepository.findByEmail("eu@email.com")).thenReturn(Optional.of(buildUser(1L, "eu@email.com", true)));
            MockMultipartFile foto = new MockMultipartFile("photo", "foto.jpg", "image/jpeg", JPG);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.uploadPhoto(2L, foto));
            Mockito.verify(photoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Remove a foto e limpa a data da foto")
        void deveRemoverFoto() {
            User usuario = usuarioComAcesso();
            usuario.setPhotoUpdatedAt(LocalDateTime.now());
            Mockito.when(userRepository.save(usuario)).thenReturn(usuario);

            User resultado = userService.deletePhoto(2L);

            Mockito.verify(photoRepository).deleteByUserId(2L);
            Assertions.assertNull(resultado.getPhotoUpdatedAt());
        }
    }

    @Nested
    @DisplayName("Testes do método findAllUsers")
    class FindAllUsersTests {

        @Test
        @DisplayName("Admin lista todos, com filtro de empresa e inativos repassados à consulta")
        void deveListarTodosQuandoAdmin() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(userRepository.search(Mockito.eq(""), Mockito.eq(5L), Mockito.eq(true), Mockito.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(buildUser(1L, "a@a.com", true))));

            Page<User> resultado = userService.findAllUsers(null, 5L, true, 0, 10);

            Assertions.assertEquals(1, resultado.getTotalElements());
            Mockito.verify(userRepository, Mockito.never())
                    .searchMembersInSharedBoards(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any());
        }

        @Test
        @DisplayName("Quem não é admin vê só usuários ativos de boards compartilhados")
        void deveListarUsuariosDeBoards() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("me@email.com");
            Mockito.when(userRepository.searchMembersInSharedBoards(
                            Mockito.eq("me@email.com"), Mockito.eq(""), Mockito.isNull(), Mockito.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(buildUser(2L, "colega@email.com", true))));

            // includeInactive é ignorado para quem não é admin.
            Page<User> resultado = userService.findAllUsers(null, null, true, 0, 10);

            Assertions.assertEquals(1, resultado.getTotalElements());
            Mockito.verify(userRepository, Mockito.never()).search(Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any());
        }

        @Test
        @DisplayName("Deve pedir a página com ordenação por nome e desempate por id")
        void devePedirPaginaOrdenada() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(userRepository.search(Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any())).thenReturn(Page.empty());

            userService.findAllUsers("  Ana ", null, false, 2, 5);

            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            Mockito.verify(userRepository).search(Mockito.eq("ana"), Mockito.isNull(), Mockito.eq(false), pageable.capture());
            Assertions.assertEquals(2, pageable.getValue().getPageNumber());
            Assertions.assertEquals(5, pageable.getValue().getPageSize());
            Assertions.assertEquals(Sort.by("name", "id"), pageable.getValue().getSort());
        }

        @Test
        @DisplayName("Deve recusar tamanho de página acima do máximo")
        void deveRecusarTamanhoAcimaDoMaximo() {
            Assertions.assertThrows(BusinessRuleException.class, () -> userService.findAllUsers(null, null, false, 0, 51));
            Mockito.verifyNoInteractions(userRepository);
        }

        @Test
        @DisplayName("Deve recusar página negativa")
        void deveRecusarPaginaNegativa() {
            Assertions.assertThrows(BusinessRuleException.class, () -> userService.findAllUsers(null, null, false, -1, 10));
            Mockito.verifyNoInteractions(userRepository);
        }
    }

    @Nested
    @DisplayName("Testes dos totais e da reativação")
    class CountsAndReactivateTests {

        @Test
        @DisplayName("Admin vê o total com inativos e o número de ativos")
        void adminVeTotalEAtivos() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(userRepository.count()).thenReturn(8L);
            Mockito.when(userRepository.countByIsActiveTrue()).thenReturn(6L);

            UserCountsDTO totais = userService.countUsers();

            Assertions.assertEquals(8, totais.total());
            Assertions.assertEquals(6, totais.active());
        }

        @Test
        @DisplayName("Quem não é admin vê os ativos que enxerga nos dois números")
        void naoAdminVeSoAtivosVisiveis() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("me@email.com");
            Mockito.when(userRepository.countMembersInSharedBoards("me@email.com")).thenReturn(3L);

            UserCountsDTO totais = userService.countUsers();

            Assertions.assertEquals(3, totais.total());
            Assertions.assertEquals(3, totais.active());
        }

        @Test
        @DisplayName("Reativar libera o acesso")
        void deveReativar() {
            User inativo = buildUser(4L, "x@email.com", false);
            Mockito.when(userRepository.findById(4L)).thenReturn(Optional.of(inativo));
            Mockito.when(userRepository.save(inativo)).thenReturn(inativo);

            User resultado = userService.reactivateUser(4L);

            Assertions.assertTrue(resultado.getActive());
        }

        @Test
        @DisplayName("Gestor não reativa um ADMIN")
        void gestorNaoReativaAdmin() {
            User inativo = buildUser(4L, "x@email.com", false);
            inativo.setRole(new Role("ADMIN", "ROLE_ADMIN", "Administrador"));
            Mockito.when(userRepository.findById(4L)).thenReturn(Optional.of(inativo));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);

            Assertions.assertThrows(ForbiddenException.class, () -> userService.reactivateUser(4L));
            Assertions.assertFalse(inativo.getActive());
        }
    }

    @Nested
    @DisplayName("Testes do método login")
    class LoginTests {

        private static final String IP = "10.0.0.1";

        @Test
        @DisplayName("Deve fazer login com sucesso e zerar as tentativas")
        void deveFazerLoginComSucesso() {
            User user = buildUser(1L, "user@email.com", true);
            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("senha123", "encoded")).thenReturn(true);

            User resultado = userService.login("user@email.com", "senha123", IP);

            Assertions.assertEquals("user@email.com", resultado.getEmail());
            Mockito.verify(loginAttempts).reset(IP, "user@email.com");
        }

        @Test
        @DisplayName("Deve aceitar o e-mail digitado com maiúsculas")
        void deveAceitarEmailComMaiusculas() {
            User user = buildUser(1L, "user@email.com", true);
            Mockito.when(userRepository.findByEmail("User@Email.com")).thenReturn(Optional.empty());
            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("senha123", "encoded")).thenReturn(true);

            Assertions.assertEquals(user, userService.login("User@Email.com", "senha123", IP));
        }

        @Test
        @DisplayName("Deve lançar a mensagem genérica e contar a tentativa quando a senha está errada")
        void deveLancarExcecaoSenhaIncorreta() {
            User user = buildUser(1L, "user@email.com", true);
            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("errada", "encoded")).thenReturn(false);

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> userService.login("user@email.com", "errada", IP)
            );
            Assertions.assertEquals("E-mail ou senha inválidos.", exception.getMessage());
            Mockito.verify(loginAttempts).registerFailure(IP, "user@email.com");
        }

        @Test
        @DisplayName("E-mail inexistente recebe a mesma mensagem e também conta tentativa")
        void deveLancarExcecaoEmailInexistente() {
            Mockito.when(userRepository.findByEmail("x@email.com")).thenReturn(Optional.empty());

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> userService.login("x@email.com", "qualquer", IP)
            );
            Assertions.assertEquals("E-mail ou senha inválidos.", exception.getMessage());
            Mockito.verify(loginAttempts).registerFailure(IP, "x@email.com");
        }

        @Test
        @DisplayName("Bloqueado, não confere a senha")
        void bloqueadoNaoConfereSenha() {
            Mockito.doThrow(new AccountLockedException(10)).when(loginAttempts).ensureNotLocked(IP, "user@email.com");

            Assertions.assertThrows(
                    AccountLockedException.class,
                    () -> userService.login("user@email.com", "senha123", IP)
            );
            Mockito.verifyNoInteractions(passwordEncoder);
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando usuário está inativo")
        void deveLancarExcecaoUsuarioInativo() {
            User user = buildUser(1L, "user@email.com", false);
            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("senha123", "encoded")).thenReturn(true);

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> userService.login("user@email.com", "senha123", IP)
            );
            Assertions.assertEquals("Usuário desativado.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("Testes da normalização do e-mail")
    class NormalizacaoEmailTests {

        @Test
        @DisplayName("O cadastro grava o e-mail em minúsculas e recusa duplicado com outra caixa")
        void cadastroNormaliza() {
            Mockito.when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.of(buildUser(1L, "maria@email.com", true)));
            UserRequestDTO dto = new UserRequestDTO("Maria", "Maria@Email.com", "senha123", null, null, null, null, null, null);

            Assertions.assertThrows(BusinessRuleException.class, () -> userService.register(dto));
        }

        @Test
        @DisplayName("Corrige e-mail antigo com maiúsculas")
        void corrigeEmailAntigo() {
            User user = buildUser(1L, "Caso@Email.com", true);
            Mockito.when(userRepository.findWithUppercaseEmail()).thenReturn(List.of(user));
            Mockito.when(userRepository.findByEmail("caso@email.com")).thenReturn(Optional.empty());

            userService.normalizeStoredEmails();

            Assertions.assertEquals("caso@email.com", user.getEmail());
            Mockito.verify(userRepository).save(user);
        }

        @Test
        @DisplayName("Não altera o e-mail antigo se já existir conta com ele em minúsculas")
        void naoJuntaContas() {
            User user = buildUser(1L, "Caso@Email.com", true);
            Mockito.when(userRepository.findWithUppercaseEmail()).thenReturn(List.of(user));
            Mockito.when(userRepository.findByEmail("caso@email.com")).thenReturn(Optional.of(buildUser(2L, "caso@email.com", true)));

            userService.normalizeStoredEmails();

            Assertions.assertEquals("Caso@Email.com", user.getEmail());
            Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Testes do método findById")
    class FindByIdTests {

        @Test
        @DisplayName("Admin/manager deve obter qualquer usuário ativo")
        void adminDeveObterUsuario() {
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser(1L, "a@a.com", true)));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(true);

            User resultado = userService.findById(1L);

            Assertions.assertEquals("a@a.com", resultado.getEmail());
        }

        @Test
        @DisplayName("Usuário comum deve obter o próprio perfil")
        void deveObterProprioPerfil() {
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser(1L, "me@email.com", true)));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("me@email.com");
            Mockito.when(userRepository.findByEmail("me@email.com"))
                    .thenReturn(Optional.of(buildUser(1L, "me@email.com", true)));

            User resultado = userService.findById(1L);

            Assertions.assertEquals(1L, resultado.getId());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o usuário não existe")
        void deveLancarExcecaoQuandoNaoExiste() {
            Mockito.when(userRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.findById(99L));
        }

        @Test
        @DisplayName("Deve negar acesso ao perfil de outro usuário quando não é admin/manager")
        void deveNegarAcessoAOutroPerfil() {
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser(1L, "alvo@email.com", true)));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("outro@email.com");
            Mockito.when(userRepository.findByEmail("outro@email.com"))
                    .thenReturn(Optional.of(buildUser(2L, "outro@email.com", true)));

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.findById(1L));
        }
    }

    @Nested
    @DisplayName("Testes do método findMe")
    class FindMeTests {

        @Test
        @DisplayName("Deve retornar o usuário autenticado pelo e-mail")
        void deveRetornarUsuarioAutenticado() {
            Mockito.when(userRepository.findByEmail("me@email.com"))
                    .thenReturn(Optional.of(buildUser(1L, "me@email.com", true)));

            User resultado = userService.findMe("me@email.com");

            Assertions.assertEquals("me@email.com", resultado.getEmail());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o e-mail não existe")
        void deveLancarExcecaoQuandoNaoEncontrado() {
            Mockito.when(userRepository.findByEmail("x@email.com")).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.findMe("x@email.com"));
        }
    }

    @Nested
    @DisplayName("Testes do método createUser")
    class CreateUserTests {

        @Test
        @DisplayName("Deve criar usuário administrativamente com sucesso")
        void deveCriarComSucesso() {
            User novo = new User();
            novo.setEmail("novo@email.com");
            novo.setPassword("raw");
            Role role = new Role("USER", "ROLE_USER", "Usuário padrão");

            Mockito.when(userRepository.findByEmail("novo@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findById(2L)).thenReturn(Optional.of(role));
            Mockito.when(passwordEncoder.encode("raw")).thenReturn("encoded");
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.createUser(novo, 2L);

            Assertions.assertTrue(resultado.getActive());
            Assertions.assertEquals("encoded", resultado.getPassword());
            Assertions.assertEquals(role, resultado.getRole());
        }

        @Test
        @DisplayName("Gestor não pode criar usuário com papel ADMIN ou MANAGER")
        void gestorNaoCriaPapelElevado() {
            User novo = new User();
            novo.setEmail("novo@email.com");
            novo.setPassword("raw");

            Mockito.when(userRepository.findByEmail("novo@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findById(1L)).thenReturn(Optional.of(new Role("ADMIN", "ROLE_ADMIN", "Administrador")));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);

            Assertions.assertThrows(ForbiddenException.class, () -> userService.createUser(novo, 1L));
            Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("ADMIN pode criar usuário com qualquer papel")
        void adminCriaPapelElevado() {
            User novo = new User();
            novo.setEmail("novo@email.com");
            novo.setPassword("raw");
            Role admin = new Role("ADMIN", "ROLE_ADMIN", "Administrador");

            Mockito.when(userRepository.findByEmail("novo@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findById(1L)).thenReturn(Optional.of(admin));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(passwordEncoder.encode("raw")).thenReturn("encoded");
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            Assertions.assertEquals(admin, userService.createUser(novo, 1L).getRole());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando o e-mail já está em uso")
        void deveLancarExcecaoEmailEmUso() {
            User novo = new User();
            novo.setEmail("dup@email.com");
            Mockito.when(userRepository.findByEmail("dup@email.com")).thenReturn(Optional.of(new User()));

            Assertions.assertThrows(BusinessRuleException.class, () -> userService.createUser(novo, 1L));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando o roleId é nulo")
        void deveLancarExcecaoRoleIdNulo() {
            User novo = new User();
            novo.setEmail("novo@email.com");
            Mockito.when(userRepository.findByEmail("novo@email.com")).thenReturn(Optional.empty());

            Assertions.assertThrows(BusinessRuleException.class, () -> userService.createUser(novo, null));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o perfil não existe")
        void deveLancarExcecaoRoleNaoEncontrada() {
            User novo = new User();
            novo.setEmail("novo@email.com");
            Mockito.when(userRepository.findByEmail("novo@email.com")).thenReturn(Optional.empty());
            Mockito.when(roleRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.createUser(novo, 99L));
        }
    }

    @Nested
    @DisplayName("Testes do método updateUser")
    class UpdateUserTests {

        @Test
        @DisplayName("Admin/gestor atualiza os campos e o cargo, a senioridade e o setor")
        void deveAtualizarCamposInformados() {
            User existente = buildUser(1L, "user@email.com", true);
            existente.setName("Nome Antigo");
            JobTitle dev = new JobTitle();
            dev.setId(3L);
            dev.setName("Dev");
            UserUpdateDTO dto = new UserUpdateDTO("Nome Novo", "11 90000-0000", 3L,
                    null, null, null, null, null, null);

            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(true);
            Mockito.when(catalogService.resolveForUser(Mockito.any(), Mockito.any(), Mockito.any()))
                    .thenAnswer(inv -> inv.getArgument(0) == UserCatalog.JOB_TITLE ? dev : null);
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.updateUser(1L, dto);

            Assertions.assertEquals("Nome Novo", resultado.getName());
            Assertions.assertSame(dev, resultado.getJobTitle());
            Assertions.assertNull(resultado.getSeniority());
        }

        @Test
        @DisplayName("No próprio perfil, quem não é admin/gestor não muda cargo, senioridade e setor")
        void naoAdminNaoMudaCargo() {
            User existente = buildUser(1L, "user@email.com", true);
            JobTitle atual = new JobTitle();
            atual.setId(3L);
            existente.setJobTitle(atual);
            UserUpdateDTO dto = new UserUpdateDTO("Nome Novo", null, 9L, 9L, 9L, null, null, null, null);

            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(existente));
            Mockito.when(securityUtils.isAdminOrManager()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("user@email.com");
            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(existente));
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.updateUser(1L, dto);

            Assertions.assertSame(atual, resultado.getJobTitle());
            Mockito.verifyNoInteractions(catalogService);
        }
    }

    @Nested
    @DisplayName("Testes do método changePassword")
    class ChangePasswordTests {

        @Test
        @DisplayName("Deve alterar a senha com sucesso")
        void deveAlterarSenhaComSucesso() {
            User user = buildUser(1L, "user@email.com", true);
            PasswordChangeDTO dto = new PasswordChangeDTO("atual", "novaSenha123");

            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("atual", "encoded")).thenReturn(true);
            Mockito.when(passwordEncoder.encode("novaSenha123")).thenReturn("novaEncoded");

            userService.changePassword("user@email.com", dto);

            Assertions.assertEquals("novaEncoded", user.getPassword());
            Mockito.verify(userRepository).save(user);
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando a senha atual está incorreta")
        void deveLancarExcecaoSenhaAtualIncorreta() {
            User user = buildUser(1L, "user@email.com", true);
            PasswordChangeDTO dto = new PasswordChangeDTO("errada", "novaSenha123");

            Mockito.when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
            Mockito.when(passwordEncoder.matches("errada", "encoded")).thenReturn(false);

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> userService.changePassword("user@email.com", dto));
        }
    }

    @Nested
    @DisplayName("Testes do método changeRole")
    class ChangeRoleTests {

        @Test
        @DisplayName("Deve alterar o perfil do usuário com sucesso")
        void deveAlterarRoleComSucesso() {
            User user = buildUser(1L, "user@email.com", true);
            Role role = new Role("MANAGER", "ROLE_MANAGER", "Gestor");

            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(user));
            Mockito.when(roleRepository.findById(2L)).thenReturn(Optional.of(role));
            Mockito.when(userRepository.save(Mockito.any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            User resultado = userService.changeRole(1L, 2L);

            Assertions.assertEquals(role, resultado.getRole());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o usuário não existe")
        void deveLancarExcecaoUsuarioNaoEncontrado() {
            Mockito.when(userRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.changeRole(99L, 1L));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o perfil não existe")
        void deveLancarExcecaoPerfilNaoEncontrado() {
            User user = buildUser(1L, "user@email.com", true);
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(user));
            Mockito.when(roleRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.changeRole(1L, 99L));
        }

        @Test
        @DisplayName("Não deixa o administrador alterar o próprio perfil")
        void naoDeveAlterarProprioPerfil() {
            User admin = buildUser(1L, "admin@email.com", true);
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("ADMIN@email.com");

            BusinessRuleException erro = Assertions.assertThrows(BusinessRuleException.class, () -> userService.changeRole(1L, 3L));

            Assertions.assertEquals("Você não pode alterar o seu próprio perfil de acesso.", erro.getMessage());
            Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Testes do método deleteUser")
    class DeleteUserTests {

        @Test
        @DisplayName("Deve desativar o usuário e removê-lo de boards e cards")
        void deveDesativarUsuario() {
            User user = buildUser(1L, "user@email.com", true);
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(user));

            userService.deleteUser(1L);

            Assertions.assertFalse(user.getActive());
            Mockito.verify(boardRepository).removeUserFromAllBoards(1L);
            Mockito.verify(cardRepository).removeUserFromAllCards(1L);
            Mockito.verify(userRepository).save(user);
        }

        @Test
        @DisplayName("Ninguém desativa a própria conta, o que garante que sempre sobra um ADMIN")
        void naoDesativaPropriaConta() {
            User admin = buildUser(1L, "admin@email.com", true);
            admin.setRole(new Role("ADMIN", "ROLE_ADMIN", "Administrador"));
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("ADMIN@email.com");

            Assertions.assertThrows(BusinessRuleException.class, () -> userService.deleteUser(1L));
            Assertions.assertTrue(admin.getActive());
        }

        @Test
        @DisplayName("Gestor não desativa um ADMIN")
        void gestorNaoDesativaAdmin() {
            User admin = buildUser(1L, "admin@email.com", true);
            admin.setRole(new Role("ADMIN", "ROLE_ADMIN", "Administrador"));
            Mockito.when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("gestor@email.com");
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);

            Assertions.assertThrows(ForbiddenException.class, () -> userService.deleteUser(1L));
            Assertions.assertTrue(admin.getActive());
            Mockito.verifyNoInteractions(boardRepository);
        }

        @Test
        @DisplayName("Um ADMIN desativa outro ADMIN")
        void adminDesativaOutroAdmin() {
            User outro = buildUser(2L, "outro@email.com", true);
            outro.setRole(new Role("ADMIN", "ROLE_ADMIN", "Administrador"));
            Mockito.when(userRepository.findById(2L)).thenReturn(Optional.of(outro));
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("admin@email.com");
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            userService.deleteUser(2L);

            Assertions.assertFalse(outro.getActive());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando o usuário não existe")
        void deveLancarExcecaoAoDeletarInexistente() {
            Mockito.when(userRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(99L));
        }
    }

    @Nested
    @DisplayName("Testes do método isOwnProfile")
    class IsOwnProfileTests {

        @Test
        @DisplayName("Deve retornar true quando o e-mail pertence ao próprio id")
        void deveRetornarTrue() {
            Mockito.when(userRepository.findByEmail("me@email.com"))
                    .thenReturn(Optional.of(buildUser(1L, "me@email.com", true)));

            Assertions.assertTrue(userService.isOwnProfile(1L, "me@email.com"));
        }

        @Test
        @DisplayName("Deve retornar false quando o e-mail não existe")
        void deveRetornarFalse() {
            Mockito.when(userRepository.findByEmail("x@email.com")).thenReturn(Optional.empty());

            Assertions.assertFalse(userService.isOwnProfile(1L, "x@email.com"));
        }
    }
}
