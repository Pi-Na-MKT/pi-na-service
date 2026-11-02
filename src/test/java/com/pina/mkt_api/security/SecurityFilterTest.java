package com.pina.mkt_api.security;

import com.pina.mkt_api.entities.Role;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.repositories.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

// O token só prova quem é a pessoa: se ela ainda pode entrar e com qual papel vem do banco.
@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe SecurityFilter")
class SecurityFilterTest {

    private static final String EMAIL = "pessoa@email.com";

    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private SecurityFilter securityFilter;

    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private User buildUser(String roleKey, boolean active) {
        User user = new User();
        user.setEmail(EMAIL);
        user.setActive(active);
        user.setRole(new Role("PAPEL", roleKey, "Papel de teste"));
        return user;
    }

    private void prepararTokenValido() {
        Mockito.when(jwtUtil.extractEmail("token")).thenReturn(EMAIL);
        Mockito.when(jwtUtil.isTokenValid("token", EMAIL)).thenReturn(true);
    }

    private Authentication filtrar() throws Exception {
        securityFilter.doFilter(request, new MockHttpServletResponse(), filterChain);
        Mockito.verify(filterChain).doFilter(Mockito.any(), Mockito.any());
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    @DisplayName("Autentica o usuário ativo com o papel gravado no banco")
    void autenticaComPapelDoBanco() throws Exception {
        prepararTokenValido();
        Mockito.when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(buildUser("ROLE_USER", true)));

        Authentication autenticacao = filtrar();

        Assertions.assertEquals(EMAIL, autenticacao.getName());
        Assertions.assertEquals(1, autenticacao.getAuthorities().size());
        Assertions.assertEquals("ROLE_USER", autenticacao.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    @DisplayName("Não autentica usuário desativado, mesmo com token válido")
    void naoAutenticaUsuarioDesativado() throws Exception {
        prepararTokenValido();
        Mockito.when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(buildUser("ROLE_ADMIN", false)));

        Assertions.assertNull(filtrar());
    }

    @Test
    @DisplayName("Não autentica quando o usuário do token não existe mais")
    void naoAutenticaUsuarioInexistente() throws Exception {
        prepararTokenValido();
        Mockito.when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        Assertions.assertNull(filtrar());
    }

    @Test
    @DisplayName("Com token inválido, nem consulta o banco")
    void tokenInvalidoNaoConsultaBanco() throws Exception {
        Mockito.when(jwtUtil.extractEmail("token")).thenThrow(new IllegalArgumentException("token inválido"));

        Assertions.assertNull(filtrar());
        Mockito.verifyNoInteractions(userRepository);
    }
}
