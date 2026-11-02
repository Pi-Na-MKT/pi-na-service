package com.pina.mkt_api.exceptions;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@DisplayName("Testes do GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Arquivo acima do limite do Spring responde 413 com mensagem, e não 500")
    void arquivoGrandeResponde413() {
        ProblemDetail problem = handler.handleMaxUploadSize(new MaxUploadSizeExceededException(10L * 1024 * 1024));

        Assertions.assertEquals(413, problem.getStatus());
        Assertions.assertEquals("Arquivo Muito Grande", problem.getTitle());
        Assertions.assertEquals("O arquivo passa do limite de 10 MB.", problem.getDetail());
    }
}
