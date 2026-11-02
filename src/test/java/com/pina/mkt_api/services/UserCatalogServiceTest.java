package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.CatalogItem;
import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Seniority;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.JobTitleRepository;
import com.pina.mkt_api.repositories.SectorRepository;
import com.pina.mkt_api.repositories.SeniorityRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe UserCatalogService")
class UserCatalogServiceTest {

    @Mock
    private JobTitleRepository jobTitleRepository;
    @Mock
    private SeniorityRepository seniorityRepository;
    @Mock
    private SectorRepository sectorRepository;

    private UserCatalogService service;

    @BeforeEach
    void setUp() {
        service = new UserCatalogService(jobTitleRepository, seniorityRepository, sectorRepository);
    }

    private JobTitle cargo(Long id, String name, boolean active) {
        JobTitle cargo = new JobTitle();
        cargo.setId(id);
        cargo.setName(name);
        cargo.setActive(active);
        return cargo;
    }

    @Test
    @DisplayName("Cria o item no repositório do cadastro, com o nome sem espaços sobrando")
    void deveCriar() {
        Mockito.when(jobTitleRepository.findByNameIgnoreCase("Front-end")).thenReturn(Optional.empty());
        Mockito.when(jobTitleRepository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));

        CatalogItem criado = service.create(UserCatalog.JOB_TITLE, "  Front-end ");

        Assertions.assertInstanceOf(JobTitle.class, criado);
        Assertions.assertEquals("Front-end", criado.getName());
        Assertions.assertTrue(criado.getActive());
        Mockito.verifyNoInteractions(seniorityRepository, sectorRepository);
    }

    @Test
    @DisplayName("Recusa nome repetido, sem diferenciar maiúsculas")
    void deveRecusarNomeRepetido() {
        Mockito.when(seniorityRepository.findByNameIgnoreCase("pleno"))
                .thenReturn(Optional.of(new Seniority()));

        BusinessRuleException erro = Assertions.assertThrows(BusinessRuleException.class,
                () -> service.create(UserCatalog.SENIORITY, "pleno"));

        Assertions.assertEquals("Já existe uma senioridade com esse nome.", erro.getMessage());
    }

    @Test
    @DisplayName("Renomear para o próprio nome não conta como repetido")
    void deveRenomearMantendoONome() {
        JobTitle atual = cargo(1L, "Dev", true);
        Mockito.when(jobTitleRepository.findById(1L)).thenReturn(Optional.of(atual));
        Mockito.when(jobTitleRepository.findByNameIgnoreCase("DEV")).thenReturn(Optional.of(atual));
        Mockito.when(jobTitleRepository.save(atual)).thenReturn(atual);

        Assertions.assertEquals("DEV", service.rename(UserCatalog.JOB_TITLE, 1L, "DEV").getName());
    }

    @Test
    @DisplayName("Desativa o item")
    void deveDesativar() {
        JobTitle atual = cargo(1L, "Dev", true);
        Mockito.when(jobTitleRepository.findById(1L)).thenReturn(Optional.of(atual));
        Mockito.when(jobTitleRepository.save(atual)).thenReturn(atual);

        Assertions.assertFalse(service.setActive(UserCatalog.JOB_TITLE, 1L, false).getActive());
    }

    @Test
    @DisplayName("Item inexistente gera 'não encontrado' com o nome do cadastro")
    void itemInexistente() {
        Mockito.when(sectorRepository.findById(9L)).thenReturn(Optional.empty());

        ResourceNotFoundException erro = Assertions.assertThrows(ResourceNotFoundException.class,
                () -> service.setActive(UserCatalog.SECTOR, 9L, true));

        Assertions.assertEquals("Setor não encontrado.", erro.getMessage());
    }

    @Test
    @DisplayName("Usuário não pode receber item inativo")
    void recusaItemInativoNovo() {
        Mockito.when(jobTitleRepository.findById(2L)).thenReturn(Optional.of(cargo(2L, "Antigo", false)));

        BusinessRuleException erro = Assertions.assertThrows(BusinessRuleException.class,
                () -> service.resolveForUser(UserCatalog.JOB_TITLE, 2L, null));

        Assertions.assertEquals("Cargo inativo não pode ser escolhido.", erro.getMessage());
    }

    @Test
    @DisplayName("Quem já tem um item inativo continua com ele ao salvar o perfil")
    void mantemItemInativoAtual() {
        JobTitle atual = cargo(2L, "Antigo", false);

        Assertions.assertSame(atual, service.resolveForUser(UserCatalog.JOB_TITLE, 2L, atual));
        Mockito.verifyNoInteractions(jobTitleRepository);
    }

    @Test
    @DisplayName("null remove o vínculo")
    void nullRemoveVinculo() {
        Assertions.assertNull(service.resolveForUser(UserCatalog.JOB_TITLE, null, cargo(2L, "Dev", true)));
    }

    @Test
    @DisplayName("Cadastro desconhecido na URL gera 'não encontrado'")
    void cadastroDesconhecido() {
        Assertions.assertThrows(ResourceNotFoundException.class, () -> UserCatalog.fromPath("departamentos"));
        Assertions.assertEquals(UserCatalog.SECTOR, UserCatalog.fromPath("sectors"));
    }
}
