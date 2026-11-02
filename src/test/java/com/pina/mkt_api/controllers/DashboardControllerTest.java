package com.pina.mkt_api.controllers;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.enums.Priority;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.JwtUtil;
import com.pina.mkt_api.services.DashboardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DashboardController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Testes do DashboardController")
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardService service;
    @MockBean
    private JwtUtil jwtUtil;
    // O SecurityFilter consulta o usuário no banco.
    @MockBean
    private UserRepository userRepository;

    private Card cardDaEmpresa(Long companyId) {
        Company company = new Company();
        company.setId(companyId);
        Board board = new Board();
        board.setCompany(company);
        BoardColumn column = new BoardColumn();
        column.setBoard(board);
        User ana = new User();
        ana.setId(7L);
        ana.setName("Ana Souza");

        Card card = new Card();
        card.setId(1L);
        card.setTitle("Revisar proposta");
        card.setPriority(Priority.HIGH);
        card.setCompleted(false);
        card.setColumn(column);
        card.setAssignedUsers(List.of(ana));
        return card;
    }

    @Test
    @DisplayName("Devolve os cards com a empresa e os responsáveis, repassando o filtro de empresa")
    void deveListarCards() throws Exception {
        Mockito.when(service.findCards(5L)).thenReturn(List.of(cardDaEmpresa(5L)));

        mockMvc.perform(get("/api/dashboard/cards").param("companyId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Revisar proposta"))
                .andExpect(jsonPath("$[0].companyId").value(5))
                .andExpect(jsonPath("$[0].priority").value("HIGH"))
                .andExpect(jsonPath("$[0].assignedUsers[0].name").value("Ana Souza"));
    }

    @Test
    @DisplayName("Sem filtro, pede os cards de todas as empresas")
    void semFiltro() throws Exception {
        Mockito.when(service.findCards(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/dashboard/cards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
