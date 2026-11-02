package com.pina.mkt_api.services;

import com.pina.mkt_api.exceptions.AccountLockedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Limita as tentativas de login com senha errada (OWASP A07). A contagem é por IP + e-mail, não
// pela conta: assim, quem erra de propósito bloqueia só a si mesmo, e não o dono do e-mail.
// Vale igual para e-mail que não existe, para o bloqueio não revelar quais contas existem.
// Um segundo limite, só por IP, freia quem testa uma senha em muitos e-mails.
// A contagem fica em memória: é zerada ao reiniciar e vale para uma instância do backend.
@Service
public class LoginAttemptService {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private record Attempt(int count, boolean locked, Instant expiresAt) {
    }

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final int maxAttemptsPerIp;
    private final Duration lockDuration;

    // Fora do construtor para os testes conseguirem avançar o relógio.
    Clock clock = Clock.systemUTC();

    public LoginAttemptService(@Value("${security.login.max-attempts:3}") int maxAttempts,
                               @Value("${security.login.max-attempts-per-ip:20}") int maxAttemptsPerIp,
                               @Value("${security.login.lock-minutes:15}") long lockMinutes) {
        this.maxAttempts = maxAttempts;
        this.maxAttemptsPerIp = maxAttemptsPerIp;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    public void ensureNotLocked(String ip, String email) {
        throwIfLocked(pairKey(ip, email));
        throwIfLocked(ip);
    }

    public void registerFailure(String ip, String email) {
        count(pairKey(ip, email), maxAttempts);
        count(ip, maxAttemptsPerIp);
        ensureNotLocked(ip, email);
    }

    // Login certo zera só a contagem do par; o limite por IP continua valendo.
    public void reset(String ip, String email) {
        attempts.remove(pairKey(ip, email));
    }

    private void count(String key, int limit) {
        Instant now = clock.instant();
        if (attempts.size() >= MAX_TRACKED_KEYS) {
            attempts.values().removeIf(attempt -> !attempt.expiresAt().isAfter(now));
        }
        attempts.compute(key, (k, current) -> {
            int total = current == null || !current.expiresAt().isAfter(now) ? 1 : current.count() + 1;
            return new Attempt(total, total >= limit, now.plus(lockDuration));
        });
    }

    private void throwIfLocked(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt == null || !attempt.locked()) return;

        Duration remaining = Duration.between(clock.instant(), attempt.expiresAt());
        if (remaining.isNegative() || remaining.isZero()) {
            attempts.remove(key);
            return;
        }
        throw new AccountLockedException(Math.max(1, (remaining.getSeconds() + 59) / 60));
    }

    private static String pairKey(String ip, String email) {
        return ip + "|" + email;
    }
}
