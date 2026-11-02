package com.pina.mkt_api.controllers;

import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.JwtUtil;
import com.pina.mkt_api.services.CompanyService;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CompanyController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Testes do CompanyController")
class CompanyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CompanyService companyService;
    @MockBean
    private JwtUtil jwtUtil;
    // O SecurityFilter consulta o usuário no banco.
    @MockBean
    private UserRepository userRepository;

    private Company buildCompany(Long id, String name, String slug) {
        Company company = new Company();
        company.setId(id);
        company.setName(name);
        company.setSlug(slug);
        company.setIsActive(true);
        return company;
    }

    @Nested
    @DisplayName("POST /api/companies")
    class CriarTests {

        @Test
        @DisplayName("Deve criar empresa e retornar 201")
        void deveCriarEmpresa() throws Exception {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");
            Mockito.when(companyService.create(Mockito.any())).thenReturn(empresa);

            String corpo = """
                    {
                        "name": "Tech Co",
                        "slug": "tech-co",
                        "active": true
                    }
                    """;

            mockMvc.perform(post("/api/companies")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().is(201))
                    .andExpect(jsonPath("$.name").value("Tech Co"))
                    .andExpect(jsonPath("$.slug").value("tech-co"));
        }
    }

    @Nested
    @DisplayName("GET /api/companies")
    class ListarTests {

        @Test
        @DisplayName("Deve listar a página de empresas com os dados de paginação")
        void deveListarEmpresas() throws Exception {
            // Página 1 (segunda página) de tamanho 2, com 5 empresas no total.
            Mockito.when(companyService.findAll("tech", false, 1, 2))
                    .thenReturn(new PageImpl<>(
                            List.of(buildCompany(1L, "Tech Co", "tech-co"), buildCompany(2L, "Tech Pina", "tech-pina")),
                            PageRequest.of(1, 2),
                            5));

            mockMvc.perform(get("/api/companies").param("page", "1").param("size", "2").param("search", "tech"))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.content[0].name").value("Tech Co"))
                    .andExpect(jsonPath("$.content[1].name").value("Tech Pina"))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3));
        }

        @Test
        @DisplayName("Repassa o pedido de incluir as inativas e ativa/desativa pelo PATCH")
        void deveRepassarInativasEStatus() throws Exception {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");
            empresa.setIsActive(false);
            Mockito.when(companyService.findAll(null, true, 0, 10)).thenReturn(Page.empty(PageRequest.of(0, 10)));
            Mockito.when(companyService.setActive(1L, false)).thenReturn(empresa);

            mockMvc.perform(get("/api/companies").param("includeInactive", "true"))
                    .andExpect(status().is(200));
            mockMvc.perform(patch("/api/companies/1/status").with(csrf())
                            .contentType(org.springframework.http.MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.active").value(false));
        }

        @Test
        @DisplayName("Deve usar página 0 e tamanho 10 quando os parâmetros não são enviados")
        void deveUsarValoresPadrao() throws Exception {
            Mockito.when(companyService.findAll(null, false, 0, 10)).thenReturn(Page.empty(PageRequest.of(0, 10)));

            mockMvc.perform(get("/api/companies"))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.totalElements").value(0));
        }

        @Test
        @DisplayName("Deve retornar 400 quando o tamanho da página é inválido")
        void deveRetornar400ComTamanhoInvalido() throws Exception {
            Mockito.when(companyService.findAll(null, false, 0, 100))
                    .thenThrow(new BusinessRuleException("O tamanho da página deve estar entre 1 e 50."));

            mockMvc.perform(get("/api/companies").param("size", "100"))
                    .andExpect(status().is(400));
        }
    }

    @Nested
    @DisplayName("Requisições mal formadas")
    class RequisicoesInvalidasTests {

        @Test
        @DisplayName("Id que não é número responde 400, e não 500")
        void idInvalidoResponde400() throws Exception {
            mockMvc.perform(get("/api/companies/NaN"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Parâmetro Inválido"))
                    .andExpect(jsonPath("$.detail").value("O valor \"NaN\" não é válido para o parâmetro \"id\"."));
            Mockito.verifyNoInteractions(companyService);
        }

        @Test
        @DisplayName("JSON inválido no corpo responde 400")
        void jsonInvalidoResponde400() throws Exception {
            mockMvc.perform(patch("/api/companies/1/status").with(csrf())
                            .contentType(org.springframework.http.MediaType.APPLICATION_JSON).content("{ isto não é json"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Requisição Inválida"));
        }
    }

    @Nested
    @DisplayName("GET /api/companies/{id}")
    class BuscarPorIdTests {

        @Test
        @DisplayName("Deve retornar empresa por id corretamente")
        void deveBuscarEmpresaPorId() throws Exception {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");
            Mockito.when(companyService.findById(1L)).thenReturn(empresa);

            mockMvc.perform(get("/api/companies/{id}", 1))
                    .andExpect(status().is(200))
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Tech Co"))
                    .andExpect(jsonPath("$.slug").value("tech-co"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando empresa não encontrada")
        void deveRetornarNotFoundQuandoNaoEncontrada() throws Exception {
            Mockito.when(companyService.findById(99L))
                    .thenThrow(new ResourceNotFoundException("Empresa não encontrada"));

            mockMvc.perform(get("/api/companies/{id}", 99))
                    .andExpect(status().is(404));
        }
    }
}
