package com.pina.mkt_api.config;

import com.pina.mkt_api.services.UserService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Ao subir a aplicação, passa para minúsculas os e-mails gravados antes de o cadastro
// normalizar o e-mail. Depois da primeira execução, não encontra mais nada para corrigir.
@Component
public class UserEmailNormalizationRunner implements ApplicationRunner {

    private final UserService userService;

    public UserEmailNormalizationRunner(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.normalizeStoredEmails();
    }
}
