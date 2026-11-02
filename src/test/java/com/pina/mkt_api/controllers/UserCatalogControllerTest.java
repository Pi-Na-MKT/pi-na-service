package com.pina.mkt_api.controllers;

import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Sector;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.JwtUtil;
import com.pina.mkt_api.services.UserCatalogService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserCatalogController.class)
@Import(UserCatalogControllerTest.MethodSecurity.class)
@DisplayName("Testes do UserCatalogController")
class UserCatalogControllerTest {

    // O @WebMvcTest não carrega o SecurityConfig; sem isto, o @PreAuthorize não seria aplicado.
    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurity {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserCatalogService service;
    @MockBean
    private JwtUtil jwtUtil;
    // O SecurityFilter consulta o usuário no banco.
    @MockBean
    private UserRepository userRepository;

    private JobTitle cargo(Long id, String name, boolean active) {
        JobTitle cargo = new JobTitle();
        cargo.setId(id);
        cargo.setName(name);
        cargo.setActive(active);
        return cargo;
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Qualquer usuário logado lista os itens de um cadastro")
    void deveListar() throws Exception {
        Mockito.when(service.findAll(UserCatalog.JOB_TITLE)).thenReturn(List.of(cargo(1L, "Dev", true), cargo(2L, "Antigo", false)));

        mockMvc.perform(get("/api/user-catalogs/job-titles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dev"))
                .andExpect(jsonPath("$[1].active").value(false));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Cadastro desconhecido retorna 404")
    void cadastroDesconhecido() throws Exception {
        mockMvc.perform(get("/api/user-catalogs/departamentos"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin cria um item e recebe 201")
    void adminCria() throws Exception {
        Sector setor = new Sector();
        setor.setId(3L);
        setor.setName("Marketing");
        Mockito.when(service.create(UserCatalog.SECTOR, "Marketing")).thenReturn(setor);

        mockMvc.perform(post("/api/user-catalogs/sectors").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Marketing\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Nome vazio retorna 400")
    void nomeVazio() throws Exception {
        mockMvc.perform(post("/api/user-catalogs/sectors").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        Mockito.verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin renomeia e desativa")
    void adminRenomeiaEDesativa() throws Exception {
        Mockito.when(service.rename(UserCatalog.JOB_TITLE, 1L, "Dev Sênior")).thenReturn(cargo(1L, "Dev Sênior", true));
        Mockito.when(service.setActive(UserCatalog.JOB_TITLE, 1L, false)).thenReturn(cargo(1L, "Dev Sênior", false));

        mockMvc.perform(put("/api/user-catalogs/job-titles/1").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Dev Sênior\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dev Sênior"));

        mockMvc.perform(patch("/api/user-catalogs/job-titles/1/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Quem não é admin recebe 403 e não altera os cadastros")
    void usuarioComumNaoAltera() throws Exception {
        mockMvc.perform(post("/api/user-catalogs/job-titles").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Dev\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso Negado"));
        Mockito.verifyNoInteractions(service);
    }
}
