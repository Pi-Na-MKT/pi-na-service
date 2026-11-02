package com.pina.mkt_api.config;

import com.pina.mkt_api.services.BoardConsolidationService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Ao subir a aplicação, junta os boards extras de empresas que ficaram com mais de um
// (dados de antes da regra "um board por empresa"). Depois da primeira execução, não encontra
// mais nada para juntar.
@Component
public class BoardConsolidationRunner implements ApplicationRunner {

    private final BoardConsolidationService consolidationService;

    public BoardConsolidationRunner(BoardConsolidationService consolidationService) {
        this.consolidationService = consolidationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        consolidationService.consolidateAll();
    }
}
