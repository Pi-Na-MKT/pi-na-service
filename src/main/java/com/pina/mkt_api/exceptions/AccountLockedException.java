package com.pina.mkt_api.exceptions;

public class AccountLockedException extends RuntimeException {

    private final long minutesRemaining;

    public AccountLockedException(long minutesRemaining) {
        super("Conta bloqueada por excesso de tentativas de login. Tente novamente em "
                + minutesRemaining + (minutesRemaining == 1 ? " minuto." : " minutos."));
        this.minutesRemaining = minutesRemaining;
    }

    public long getMinutesRemaining() {
        return minutesRemaining;
    }
}
