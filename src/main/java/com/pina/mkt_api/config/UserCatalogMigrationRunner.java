package com.pina.mkt_api.config;

import com.pina.mkt_api.services.UserCatalogMigrationService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Ao subir a aplicação, passa os cargos e senioridades antigos (texto livre) para os
// cadastros novos. Depois da primeira execução, não encontra mais nada para migrar.
@Component
public class UserCatalogMigrationRunner implements ApplicationRunner {

    private final UserCatalogMigrationService migrationService;

    public UserCatalogMigrationRunner(UserCatalogMigrationService migrationService) {
        this.migrationService = migrationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        migrationService.migrate();
    }
}
