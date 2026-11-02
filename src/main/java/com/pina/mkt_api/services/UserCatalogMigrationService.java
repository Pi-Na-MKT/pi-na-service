package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Seniority;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

// Passa os textos antigos de cargo e senioridade do usuário para os cadastros novos.
// Roda ao subir a aplicação (UserCatalogMigrationRunner); depois da primeira vez não encontra
// mais nada para migrar.
@Service
public class UserCatalogMigrationService {

    // Opções fixas que a tela antiga oferecia, gravadas em minúsculas e sem acento.
    private static final Map<String, String> LEGACY_SENIORITY_NAMES = Map.of(
            "junior", "Júnior",
            "pleno",  "Pleno",
            "senior", "Sênior"
    );

    // Com a tabela vazia, começa com as mesmas opções que a tela antiga tinha.
    private static final List<String> DEFAULT_SENIORITIES = List.of("Júnior", "Pleno", "Sênior");

    private final UserRepository userRepository;
    private final UserCatalogService catalogService;

    public UserCatalogMigrationService(UserRepository userRepository, UserCatalogService catalogService) {
        this.userRepository = userRepository;
        this.catalogService = catalogService;
    }

    @Transactional
    public void migrate() {
        if (catalogService.isEmpty(UserCatalog.SENIORITY)) {
            DEFAULT_SENIORITIES.forEach(name -> catalogService.create(UserCatalog.SENIORITY, name));
        }

        for (User user : userRepository.findWithLegacyCatalogValues()) {
            String jobTitle = user.getLegacyJobTitle();
            if (user.getJobTitle() == null && jobTitle != null && !jobTitle.isBlank()) {
                user.setJobTitle((JobTitle) catalogService.findOrCreate(UserCatalog.JOB_TITLE, jobTitle));
            }

            String seniority = user.getLegacySeniority();
            if (user.getSeniority() == null && seniority != null && !seniority.isBlank()) {
                String name = LEGACY_SENIORITY_NAMES.getOrDefault(seniority.trim().toLowerCase(), seniority);
                user.setSeniority((Seniority) catalogService.findOrCreate(UserCatalog.SENIORITY, name));
            }

            user.setLegacyJobTitle(null);
            user.setLegacySeniority(null);
            userRepository.save(user);
        }
    }
}
