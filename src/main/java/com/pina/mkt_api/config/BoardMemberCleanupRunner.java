package com.pina.mkt_api.config;

import com.pina.mkt_api.services.CardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Ao subir a aplicação, tira dos cards os responsáveis que já não são membros do board
// (dados de antes de a saída do board tirar a pessoa dos cards). Depois da primeira
// execução, não encontra mais nada para corrigir.
@Component
public class BoardMemberCleanupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BoardMemberCleanupRunner.class);

    private final CardService cardService;

    public BoardMemberCleanupRunner(CardService cardService) {
        this.cardService = cardService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int corrected = cardService.removeAssigneesOutsideBoard();
        if (corrected > 0) {
            log.info("Responsáveis fora do board removidos de {} card(s).", corrected);
        }
    }
}
