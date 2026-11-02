package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Seniority;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.repositories.UserRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da migração de cargo e senioridade em texto")
class UserCatalogMigrationServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserCatalogService catalogService;

    @InjectMocks
    private UserCatalogMigrationService migrationService;

    @Test
    @DisplayName("Com a tabela de senioridades vazia, cria Júnior, Pleno e Sênior")
    void deveCriarSenioridadesPadrao() {
        Mockito.when(catalogService.isEmpty(UserCatalog.SENIORITY)).thenReturn(true);
        Mockito.when(userRepository.findWithLegacyCatalogValues()).thenReturn(List.of());

        migrationService.migrate();

        Mockito.verify(catalogService).create(UserCatalog.SENIORITY, "Júnior");
        Mockito.verify(catalogService).create(UserCatalog.SENIORITY, "Pleno");
        Mockito.verify(catalogService).create(UserCatalog.SENIORITY, "Sênior");
    }

    @Test
    @DisplayName("Liga o usuário aos itens de mesmo nome e limpa os textos antigos")
    void deveMigrarTextos() {
        User usuario = new User();
        usuario.setLegacyJobTitle("Analista de Projetos");
        usuario.setLegacySeniority("senior");
        JobTitle cargo = new JobTitle();
        Seniority senior = new Seniority();

        Mockito.when(catalogService.isEmpty(UserCatalog.SENIORITY)).thenReturn(false);
        Mockito.when(userRepository.findWithLegacyCatalogValues()).thenReturn(List.of(usuario));
        Mockito.when(catalogService.findOrCreate(UserCatalog.JOB_TITLE, "Analista de Projetos")).thenReturn(cargo);
        Mockito.when(catalogService.findOrCreate(UserCatalog.SENIORITY, "Sênior")).thenReturn(senior);

        migrationService.migrate();

        Assertions.assertSame(cargo, usuario.getJobTitle());
        Assertions.assertSame(senior, usuario.getSeniority());
        Assertions.assertNull(usuario.getLegacyJobTitle());
        Assertions.assertNull(usuario.getLegacySeniority());
        Mockito.verify(userRepository).save(usuario);
        Mockito.verify(catalogService, Mockito.never()).create(Mockito.any(), Mockito.any());
    }

    @Test
    @DisplayName("Texto em branco só é limpo, sem criar item")
    void textoEmBrancoSoELimpo() {
        User usuario = new User();
        usuario.setLegacyJobTitle("  ");

        Mockito.when(catalogService.isEmpty(UserCatalog.SENIORITY)).thenReturn(false);
        Mockito.when(userRepository.findWithLegacyCatalogValues()).thenReturn(List.of(usuario));

        migrationService.migrate();

        Assertions.assertNull(usuario.getJobTitle());
        Assertions.assertNull(usuario.getLegacyJobTitle());
        Mockito.verify(catalogService, Mockito.never()).findOrCreate(Mockito.any(), Mockito.any());
    }
}
