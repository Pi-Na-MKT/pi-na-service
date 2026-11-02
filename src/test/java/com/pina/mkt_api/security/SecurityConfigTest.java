package com.pina.mkt_api.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Sobe a aplicação inteira (com o SecurityConfig de verdade) para conferir a resposta
// de quem chama a API sem login válido. O front sai da conta quando recebe 401.
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Testes da configuração de segurança")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Sem token, rota protegida responde 401")
    void semTokenResponde401() throws Exception {
        mockMvc.perform(get("/api/companies"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Com token inválido ou vencido, rota protegida responde 401")
    void tokenInvalidoResponde401() throws Exception {
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer token-vencido-ou-invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("O login continua liberado: credenciais erradas respondem 400, não 401")
    void loginContinuaLiberado() throws Exception {
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ninguem@example.com\",\"password\":\"errada\"}"))
                .andExpect(status().isBadRequest());
    }
}
