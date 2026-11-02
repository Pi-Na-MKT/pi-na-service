package com.pina.mkt_api.exceptions;

// O usuário tem acesso ao recurso, mas não pode executar esta ação (ex.: editar comentário de outra pessoa).
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
