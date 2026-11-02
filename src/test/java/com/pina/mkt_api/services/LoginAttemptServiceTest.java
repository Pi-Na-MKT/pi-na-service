package com.pina.mkt_api.services;

import com.pina.mkt_api.exceptions.AccountLockedException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

@DisplayName("Testes da classe LoginAttemptService")
class LoginAttemptServiceTest {

    private static final String IP = "10.0.0.1";
    private static final String OUTRO_IP = "10.0.0.2";
    private static final String EMAIL = "pessoa@email.com";

    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        service = new LoginAttemptService(3, 5, 15);
        service.clock = Clock.fixed(Instant.parse("2026-11-01T12:00:00Z"), ZoneOffset.UTC);
    }

    private void avancar(Duration tempo) {
        service.clock = Clock.offset(service.clock, tempo);
    }

    @Test
    @DisplayName("Bloqueia por 15 minutos na terceira tentativa errada")
    void bloqueiaNaTerceiraTentativa() {
        service.registerFailure(IP, EMAIL);
        service.registerFailure(IP, EMAIL);

        AccountLockedException exception = Assertions.assertThrows(
                AccountLockedException.class, () -> service.registerFailure(IP, EMAIL));

        Assertions.assertEquals(15, exception.getMinutesRemaining());
        Assertions.assertThrows(AccountLockedException.class, () -> service.ensureNotLocked(IP, EMAIL));
    }

    @Test
    @DisplayName("O bloqueio de um IP não atinge o dono do e-mail em outro IP")
    void outroIpNaoEBloqueado() {
        service.registerFailure(IP, EMAIL);
        service.registerFailure(IP, EMAIL);
        Assertions.assertThrows(AccountLockedException.class, () -> service.registerFailure(IP, EMAIL));

        Assertions.assertDoesNotThrow(() -> service.ensureNotLocked(OUTRO_IP, EMAIL));
    }

    @Test
    @DisplayName("Libera depois que o bloqueio termina")
    void liberaAoFimDoBloqueio() {
        service.registerFailure(IP, EMAIL);
        service.registerFailure(IP, EMAIL);
        Assertions.assertThrows(AccountLockedException.class, () -> service.registerFailure(IP, EMAIL));

        avancar(Duration.ofMinutes(15));

        Assertions.assertDoesNotThrow(() -> service.ensureNotLocked(IP, EMAIL));
        Assertions.assertDoesNotThrow(() -> service.registerFailure(IP, EMAIL));
    }

    @Test
    @DisplayName("Login certo zera a contagem do par IP + e-mail")
    void loginCertoZera() {
        service.registerFailure(IP, EMAIL);
        service.registerFailure(IP, EMAIL);

        service.reset(IP, EMAIL);

        Assertions.assertDoesNotThrow(() -> service.registerFailure(IP, EMAIL));
    }

    @Test
    @DisplayName("Testar muitos e-mails no mesmo IP bloqueia o IP inteiro")
    void limitaPorIp() {
        for (int i = 0; i < 4; i++) {
            service.registerFailure(IP, "email" + i + "@email.com");
        }

        Assertions.assertThrows(AccountLockedException.class, () -> service.registerFailure(IP, "novo@email.com"));
        Assertions.assertThrows(AccountLockedException.class, () -> service.ensureNotLocked(IP, "outro@email.com"));
    }
}
