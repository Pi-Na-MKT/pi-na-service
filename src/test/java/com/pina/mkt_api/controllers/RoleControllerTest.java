package com.pina.mkt_api.controllers;

import com.pina.mkt_api.entities.Role;
import com.pina.mkt_api.repositories.RoleRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RoleController.class)
@Import(RoleControllerTest.MethodSecurity.class)
@DisplayName("Testes do RoleController")
class RoleControllerTest {

    // O @WebMvcTest não carrega o SecurityConfig; sem isto, o @PreAuthorize não seria aplicado.
    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurity {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RoleRepository roleRepository;
    @MockBean
    private JwtUtil jwtUtil;
    // O SecurityFilter consulta o usuário no banco.
    @MockBean
    private UserRepository userRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN lista os perfis de acesso com id, nome e descrição")
    void adminLista() throws Exception {
        Mockito.when(roleRepository.findAll(Sort.by("id"))).thenReturn(List.of(
                new Role(1L, "ADMIN", "ROLE_ADMIN", "Administrador do sistema", null, null),
                new Role(3L, "USER", "ROLE_USER", "Usuário padrão", null, null)));

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("ADMIN"))
                .andExpect(jsonPath("$[1].description").value("Usuário padrão"))
                .andExpect(jsonPath("$[0].accessKey").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Quem não é ADMIN recebe 403")
    void usuarioComumNaoLista() throws Exception {
        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isForbidden());
        Mockito.verifyNoInteractions(roleRepository);
    }
}
