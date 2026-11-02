package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.UserDTOs.UserCountsDTO;
import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.Role;
import com.pina.mkt_api.entities.Seniority;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.entities.UserPhoto;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.JwtUtil;
import com.pina.mkt_api.security.SecurityUtils;
import com.pina.mkt_api.services.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Testes do UserController")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtUtil jwtUtil;
    // O SecurityFilter consulta o usuário no banco.
    @MockBean
    private UserRepository userRepository;
    @MockBean
    private SecurityUtils securityUtils;

    private User buildUser(Long id, String name, String email) {
        Role role = new Role();
        role.setName("USER");
        role.setAccessKey("ROLE_USER");

        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    @Nested
    @DisplayName("POST /api/users/register")
    class RegisterTests {

        @Test
        @DisplayName("Deve registrar usuário e retornar 201")
        void deveRegistrarUsuario() throws Exception {
            User usuario = buildUser(1L, "Teste", "teste@email.com");
            Mockito.when(userService.register(Mockito.any())).thenReturn(usuario);

            String corpo = """
                    {
                        "name": "Teste",
                        "email": "teste@email.com",
                        "password": "senha123"
                    }
                    """;

            mockMvc.perform(post("/api/users/register")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().is(201))
                    .andExpect(jsonPath("$.name").value("Teste"))
                    .andExpect(jsonPath("$.email").value("teste@email.com"));
        }

        @Test
        @DisplayName("Deve registrar usuário com foto (multipart) e retornar 201")
        void deveRegistrarUsuarioComFoto() throws Exception {
            User usuario = buildUser(1L, "Teste", "teste@email.com");
            usuario.setPhotoUpdatedAt(java.time.LocalDateTime.of(2026, 10, 26, 10, 0));
            Mockito.when(userService.register(Mockito.any(), Mockito.any())).thenReturn(usuario);

            MockMultipartFile dados = new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE,
                    "{\"name\":\"Teste\",\"email\":\"teste@email.com\",\"password\":\"senha123\"}".getBytes());
            MockMultipartFile foto = new MockMultipartFile("photo", "foto.png", "image/png", new byte[]{1, 2, 3});

            mockMvc.perform(multipart("/api/users/register").file(dados).file(foto).with(csrf()))
                    .andExpect(status().is(201))
                    .andExpect(jsonPath("$.name").value("Teste"))
                    .andExpect(jsonPath("$.photoUpdatedAt").exists());

            Mockito.verify(userService).register(Mockito.any(), Mockito.eq(foto));
        }
    }

    @Nested
    @DisplayName("GET /api/users/{id}/photo")
    class FotoTests {

        @Test
        @DisplayName("Deve retornar a imagem com o tipo salvo")
        void deveRetornarFoto() throws Exception {
            UserPhoto foto = new UserPhoto();
            foto.setFileData(new byte[]{1, 2, 3});
            foto.setContentType("image/png");
            Mockito.when(userService.findPhoto(1L)).thenReturn(foto);

            mockMvc.perform(get("/api/users/1/photo"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType("image/png"))
                    .andExpect(content().bytes(new byte[]{1, 2, 3}));
        }

        @Test
        @DisplayName("POST deve enviar a foto e retornar o usuário com a data da foto")
        void deveEnviarFoto() throws Exception {
            User usuario = buildUser(1L, "Teste", "teste@email.com");
            usuario.setPhotoUpdatedAt(java.time.LocalDateTime.of(2026, 10, 26, 10, 0));
            MockMultipartFile foto = new MockMultipartFile("photo", "foto.png", "image/png", new byte[]{1, 2, 3});
            Mockito.when(userService.uploadPhoto(Mockito.eq(1L), Mockito.any())).thenReturn(usuario);

            mockMvc.perform(multipart("/api/users/1/photo").file(foto).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUpdatedAt").exists());

            Mockito.verify(userService).uploadPhoto(1L, foto);
        }

        @Test
        @DisplayName("DELETE deve remover a foto e retornar o usuário sem data da foto")
        void deveRemoverFoto() throws Exception {
            Mockito.when(userService.deletePhoto(1L)).thenReturn(buildUser(1L, "Teste", "teste@email.com"));

            mockMvc.perform(delete("/api/users/1/photo").with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUpdatedAt").doesNotExist());
        }

        @Test
        @DisplayName("Deve retornar 404 quando o usuário não tem foto")
        void deveRetornar404SemFoto() throws Exception {
            Mockito.when(userService.findPhoto(1L)).thenThrow(new ResourceNotFoundException("Este usuário não tem foto"));

            mockMvc.perform(get("/api/users/1/photo"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /api/users/{id}")
    class BuscarPorIdTests {

        @Test
        @DisplayName("Deve retornar usuário por id corretamente")
        void deveRetornarUsuarioPorId() throws Exception {
            User usuario = buildUser(1L, "Teste", "teste@email.com");
            Mockito.when(userService.findById(1L)).thenReturn(usuario);

            mockMvc.perform(get("/api/users/{id}", 1))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Teste"))
                    .andExpect(jsonPath("$.email").value("teste@email.com"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando usuário não encontrado")
        void deveRetornarNotFoundQuandoNaoEncontrado() throws Exception {
            Mockito.when(userService.findById(99L))
                    .thenThrow(new ResourceNotFoundException("Usuário não encontrado"));

            mockMvc.perform(get("/api/users/{id}", 99))
                    .andExpect(status().is(404));
        }
    }

    @Nested
    @DisplayName("GET /api/users")
    class ListarTests {

        @Test
        @DisplayName("Deve listar a página de usuários com os dados de paginação")
        void deveListarUsuarios() throws Exception {
            Mockito.when(userService.findAllUsers(null, null, false, 0, 10))
                    .thenReturn(new PageImpl<>(
                            List.of(buildUser(1L, "Outro", "outro@email.com"), buildUser(2L, "Teste", "teste@email.com")),
                            PageRequest.of(0, 10),
                            2));

            mockMvc.perform(get("/api/users"))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.content[0].name").value("Outro"))
                    .andExpect(jsonPath("$.content[1].name").value("Teste"))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.totalPages").value(1));
        }

        @Test
        @DisplayName("Deve repassar página, tamanho e busca ao service")
        void deveRepassarParametros() throws Exception {
            Mockito.when(userService.findAllUsers("ana", 7L, true, 3, 5)).thenReturn(Page.empty(PageRequest.of(3, 5)));

            mockMvc.perform(get("/api/users").param("page", "3").param("size", "5").param("search", "ana").param("companyId", "7").param("includeInactive", "true"))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.page").value(3))
                    .andExpect(jsonPath("$.size").value(5));
        }

        @Test
        @DisplayName("Deve retornar 400 quando a página é negativa")
        void deveRetornar400ComPaginaNegativa() throws Exception {
            Mockito.when(userService.findAllUsers(null, null, false, -1, 10))
                    .thenThrow(new BusinessRuleException("O número da página não pode ser negativo."));

            mockMvc.perform(get("/api/users").param("page", "-1"))
                    .andExpect(status().is(400));
        }

        @Test
        @DisplayName("Deve trazer cargo, senioridade, setor, perfil, status e empresas de cada usuário")
        void deveTrazerDadosDaLinha() throws Exception {
            User usuario = buildUser(1L, "Ana", "ana@email.com");
            Seniority pleno = new Seniority();
            pleno.setId(2L);
            pleno.setName("Pleno");
            usuario.setSeniority(pleno);
            usuario.setActive(false);
            Company empresa = new Company();
            empresa.setId(5L);
            empresa.setName("Bella Casa");
            Board board = new Board();
            board.setCompany(empresa);
            usuario.setBoards(List.of(board));
            Mockito.when(userService.findAllUsers(null, null, false, 0, 10))
                    .thenReturn(new PageImpl<>(List.of(usuario), PageRequest.of(0, 10), 1));

            mockMvc.perform(get("/api/users"))
                    .andExpect(jsonPath("$.content[0].seniorityId").value(2))
                    .andExpect(jsonPath("$.content[0].seniority").value("Pleno"))
                    .andExpect(jsonPath("$.content[0].role").value("USER"))
                    .andExpect(jsonPath("$.content[0].active").value(false))
                    .andExpect(jsonPath("$.content[0].companies[0].name").value("Bella Casa"));
        }
    }

    @Nested
    @DisplayName("Totais e reativação")
    class TotaisReativacaoTests {

        @Test
        @DisplayName("Parâmetro obrigatório ausente responde 400, e não 500")
        void parametroAusenteResponde400() throws Exception {
            mockMvc.perform(patch("/api/users/4/role").with(csrf()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("O parâmetro \"roleId\" é obrigatório."));
        }

        @Test
        @DisplayName("GET /api/users/counts retorna total e ativos")
        void deveRetornarTotais() throws Exception {
            Mockito.when(userService.countUsers()).thenReturn(new UserCountsDTO(8, 6));

            mockMvc.perform(get("/api/users/counts"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(8))
                    .andExpect(jsonPath("$.active").value(6));
        }

        @Test
        @DisplayName("PATCH /api/users/{id}/reactivate retorna o usuário ativo")
        void deveReativar() throws Exception {
            User usuario = buildUser(4L, "Teste", "teste@email.com");
            usuario.setActive(true);
            Mockito.when(userService.reactivateUser(4L)).thenReturn(usuario);

            mockMvc.perform(patch("/api/users/4/reactivate").with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(true));
        }
    }

    @Nested
    @DisplayName("POST /api/users/login")
    class LoginTests {

        @Test
        @DisplayName("Deve realizar login e retornar token JWT")
        void deveRealizarLogin() throws Exception {
            User usuario = buildUser(1L, "Teste", "teste@email.com");
            Mockito.when(userService.login(Mockito.eq("teste@email.com"), Mockito.eq("senha123"), Mockito.anyString())).thenReturn(usuario);
            Mockito.when(jwtUtil.generateToken(Mockito.anyString(), Mockito.anyString()))
                    .thenReturn("mock-jwt-token");

            String corpo = """
                    {
                        "email": "teste@email.com",
                        "password": "senha123"
                    }
                    """;

            mockMvc.perform(post("/api/users/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.token").value("mock-jwt-token"))
                    .andExpect(jsonPath("$.name").value("Teste"));
        }
    }
}
