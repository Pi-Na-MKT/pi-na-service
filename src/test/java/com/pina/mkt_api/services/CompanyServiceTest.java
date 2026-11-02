package com.pina.mkt_api.services;

import com.pina.mkt_api.dtos.CompanyDTOs.CompanyRequestDTO;
import com.pina.mkt_api.dtos.CompanyDTOs.CompanyUpdateDTO;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.CompanyLogo;
import com.pina.mkt_api.enums.TagColor;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.CompanyLogoRepository;
import com.pina.mkt_api.repositories.CompanyRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe CompanyService")
class CompanyServiceTest {

    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private CompanyLogoRepository logoRepository;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private CalendarIntegration calendarIntegration;

    @InjectMocks
    private CompanyService companyService;

    // Por padrão os testes rodam como ADMIN; os de acesso trocam para quem não é.
    @BeforeEach
    void comoAdmin() {
        Mockito.lenient().when(securityUtils.isAdmin()).thenReturn(true);
    }

    private Company buildCompany(Long id, String name, String slug) {
        Company company = new Company();
        company.setId(id);
        company.setName(name);
        company.setSlug(slug);
        company.setIsActive(true);
        return company;
    }

    @Nested
    @DisplayName("Testes do método create")
    class CreateTests {

        @Test
        @DisplayName("Deve criar empresa com sucesso")
        void deveCriarEmpresaComSucesso() {
            CompanyRequestDTO dto = new CompanyRequestDTO("Tech Co", "tech-co", true);

            Mockito.when(companyRepository.existsBySlug("tech-co")).thenReturn(false);
            Mockito.when(companyRepository.save(Mockito.any(Company.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.create(dto);

            Assertions.assertNotNull(resultado);
            Assertions.assertEquals("Tech Co", resultado.getName());
            Assertions.assertEquals("tech-co", resultado.getSlug());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando slug já existe")
        void deveLancarExcecaoSlugDuplicado() {
            CompanyRequestDTO dto = new CompanyRequestDTO("Tech Co", "tech-co", true);
            Mockito.when(companyRepository.existsBySlug("tech-co")).thenReturn(true);

            BusinessRuleException exception = Assertions.assertThrows(
                    BusinessRuleException.class,
                    () -> companyService.create(dto)
            );
            Assertions.assertEquals("Já existe uma empresa cadastrada com este slug.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("Testes do método update")
    class UpdateTests {

        @Test
        @DisplayName("Gestor não ativa nem desativa empresa pela edição")
        void gestorNaoMudaStatus() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            CompanyUpdateDTO dto = new CompanyUpdateDTO(null, null, false, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(companyRepository.countBoardsInCompanyForUser(Mockito.eq(1L), Mockito.any())).thenReturn(1L);
            Mockito.when(companyRepository.save(Mockito.any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

            Assertions.assertTrue(companyService.update(1L, dto).getIsActive());
        }

        @Test
        @DisplayName("Gestor sem vínculo não edita a empresa, a logo nem o calendário")
        void gestorSemVinculoNaoAltera() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            CompanyUpdateDTO dto = new CompanyUpdateDTO("Novo", null, null, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(companyRepository.countBoardsInCompanyForUser(Mockito.eq(1L), Mockito.any())).thenReturn(0L);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.update(1L, dto));
            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.deleteLogo(1L));
            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.linkGoogleCalendar(1L));
            Mockito.verify(companyRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("setActive desativa e reativa a empresa sem apagar nada")
        void deveDesativarEReativar() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.save(empresa)).thenReturn(empresa);

            Assertions.assertFalse(companyService.setActive(1L, false).getIsActive());
            Assertions.assertTrue(companyService.setActive(1L, true).getIsActive());
            Mockito.verify(companyRepository, Mockito.never()).delete(Mockito.any());
        }

        @Test
        @DisplayName("Deve atualizar o nome da empresa sem alterar o slug")
        void deveAtualizarNomeSemAlterarSlug() {
            Company empresa = buildCompany(1L, "Old Name", "old-slug");
            CompanyUpdateDTO dto = new CompanyUpdateDTO("New Name", null, null, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.save(Mockito.any(Company.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.update(1L, dto);

            Assertions.assertEquals("New Name", resultado.getName());
            Assertions.assertEquals("old-slug", resultado.getSlug());
        }

        @Test
        @DisplayName("Deve alterar o slug quando o novo slug está disponível")
        void deveAlterarSlugDisponivel() {
            Company empresa = buildCompany(1L, "Tech", "old-slug");
            CompanyUpdateDTO dto = new CompanyUpdateDTO(null, "new-slug", null, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.existsBySlug("new-slug")).thenReturn(false);
            Mockito.when(companyRepository.save(Mockito.any(Company.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.update(1L, dto);

            Assertions.assertEquals("new-slug", resultado.getSlug());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando o novo slug já está em uso")
        void deveLancarExcecaoSlugEmUso() {
            Company empresa = buildCompany(1L, "Tech", "old-slug");
            CompanyUpdateDTO dto = new CompanyUpdateDTO(null, "taken", null, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.existsBySlug("taken")).thenReturn(true);

            Assertions.assertThrows(BusinessRuleException.class, () -> companyService.update(1L, dto));
        }

        @Test
        @DisplayName("Deve atualizar o status ativo da empresa")
        void deveAtualizarStatusAtivo() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            CompanyUpdateDTO dto = new CompanyUpdateDTO(null, null, false, null, null, null, null, null, null, null, null, null);

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(companyRepository.save(Mockito.any(Company.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.update(1L, dto);

            Assertions.assertFalse(resultado.getIsActive());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException ao atualizar empresa inexistente")
        void deveLancarExcecaoEmpresaInexistente() {
            Mockito.when(companyRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class,
                    () -> companyService.update(99L, new CompanyUpdateDTO("X", null, null, null, null, null, null, null, null, null, null, null)));
        }
    }

    @Nested
    @DisplayName("Testes do método findAll")
    class FindAllTests {

        @Test
        @DisplayName("Admin deve listar todas as empresas")
        void adminDeveListarTodas() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(companyRepository.search(Mockito.eq(""), Mockito.eq(false), Mockito.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(buildCompany(1L, "A", "a"), buildCompany(2L, "B", "b"))));

            Page<Company> resultado = companyService.findAll(null, false, 0, 10);

            Assertions.assertEquals(2, resultado.getTotalElements());
            Mockito.verify(companyRepository, Mockito.never())
                    .searchAccessibleByUserEmail(Mockito.any(), Mockito.any(), Mockito.any());
        }

        @Test
        @DisplayName("Não-admin deve listar apenas empresas acessíveis")
        void naoAdminDeveListarAcessiveis() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(companyRepository.searchAccessibleByUserEmail(
                            Mockito.eq("u@e.com"), Mockito.eq(""), Mockito.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(buildCompany(1L, "A", "a"))));

            Page<Company> resultado = companyService.findAll(null, false, 0, 10);

            Assertions.assertEquals(1, resultado.getTotalElements());
            Mockito.verify(companyRepository, Mockito.never())
                    .search(Mockito.any(), Mockito.anyBoolean(), Mockito.any());
        }

        @Test
        @DisplayName("Deve pedir a página com ordenação por nome e desempate por id")
        void devePedirPaginaOrdenada() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(companyRepository.search(Mockito.any(), Mockito.anyBoolean(), Mockito.any()))
                    .thenReturn(Page.empty());

            companyService.findAll(" Tech ", false, 1, 20);

            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            Mockito.verify(companyRepository).search(Mockito.eq("tech"), Mockito.eq(false), pageable.capture());
            Assertions.assertEquals(1, pageable.getValue().getPageNumber());
            Assertions.assertEquals(20, pageable.getValue().getPageSize());
            Assertions.assertEquals(Sort.by("name", "id"), pageable.getValue().getSort());
        }

        @Test
        @DisplayName("Deve recusar tamanho de página inválido")
        void deveRecusarTamanhoInvalido() {
            Assertions.assertThrows(BusinessRuleException.class, () -> companyService.findAll(null, false, 0, 0));
            Mockito.verifyNoInteractions(companyRepository);
        }
    }

    @Nested
    @DisplayName("Testes do método findById")
    class FindByIdTests {

        @Test
        @DisplayName("Admin deve obter qualquer empresa")
        void adminDeveObter() {
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L, "A", "a")));
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);

            Company resultado = companyService.findById(1L);

            Assertions.assertEquals("A", resultado.getName());
        }

        @Test
        @DisplayName("Não-admin com acesso deve obter a empresa")
        void naoAdminComAcessoDeveObter() {
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L, "A", "a")));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(companyRepository.countBoardsInCompanyForUser(1L, "u@e.com")).thenReturn(1L);

            Company resultado = companyService.findById(1L);

            Assertions.assertEquals("A", resultado.getName());
        }

        @Test
        @DisplayName("Não-admin sem acesso deve receber ResourceNotFoundException")
        void naoAdminSemAcesso() {
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L, "A", "a")));
            Mockito.when(securityUtils.isAdmin()).thenReturn(false);
            Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
            Mockito.when(companyRepository.countBoardsInCompanyForUser(1L, "u@e.com")).thenReturn(0L);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.findById(1L));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a empresa não existe")
        void empresaNaoExiste() {
            Mockito.when(companyRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.findById(99L));
        }
    }

    @Nested
    @DisplayName("Testes do método linkGoogleCalendar")
    class LinkGoogleCalendarTests {

        @Test
        @DisplayName("Deve vincular o calendário do Google com sucesso")
        void deveVincularComSucesso() throws Exception {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(calendarIntegration.createCalendarForCompany("Tech Co")).thenReturn("cal-123");
            Mockito.when(companyRepository.save(Mockito.any(Company.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.linkGoogleCalendar(1L);

            Assertions.assertEquals("cal-123", resultado.getGoogleCalendarId());
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando a empresa já possui calendário")
        void deveLancarExcecaoJaVinculado() {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");
            empresa.setGoogleCalendarId("existente");

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));

            Assertions.assertThrows(BusinessRuleException.class, () -> companyService.linkGoogleCalendar(1L));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando a integração falha")
        void deveLancarExcecaoQuandoIntegracaoFalha() throws Exception {
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(calendarIntegration.createCalendarForCompany("Tech Co"))
                    .thenThrow(new RuntimeException("falha na API"));

            Assertions.assertThrows(BusinessRuleException.class, () -> companyService.linkGoogleCalendar(1L));
        }

        @Test
        @DisplayName("Deve lançar BusinessRuleException quando a integração não está configurada")
        void deveLancarExcecaoSemIntegracao() {
            CompanyService servicoSemIntegracao = new CompanyService(companyRepository, logoRepository, securityUtils, null);
            Company empresa = buildCompany(1L, "Tech Co", "tech-co");

            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> servicoSemIntegracao.linkGoogleCalendar(1L));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a empresa não existe")
        void deveLancarExcecaoEmpresaInexistente() {
            Mockito.when(companyRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.linkGoogleCalendar(99L));
        }
    }

    @Nested
    @DisplayName("Testes do método delete")
    class DeleteTests {

        @Test
        @DisplayName("Deve excluir a empresa com sucesso")
        void deveExcluirComSucesso() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));

            companyService.delete(1L);

            Mockito.verify(logoRepository).deleteByCompanyId(1L);
            Mockito.verify(companyRepository).delete(empresa);
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException ao excluir empresa inexistente")
        void deveLancarExcecaoAoExcluirInexistente() {
            Mockito.when(companyRepository.findById(99L)).thenReturn(Optional.empty());

            Assertions.assertThrows(ResourceNotFoundException.class, () -> companyService.delete(99L));
        }
    }

    @Nested
    @DisplayName("Campos novos da empresa")
    class NewFieldsTests {

        @Test
        @DisplayName("Deve salvar cor, descrição e contato, e apagar campos enviados vazios")
        void deveSalvarCamposNovos() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            empresa.setWebsite("https://antigo.com");
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.save(Mockito.any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

            CompanyUpdateDTO dto = new CompanyUpdateDTO(null, null, null, TagColor.GREEN, "  Rede de clínicas  ",
                    "Saúde", "Marina", "marina@cliente.com", null, "", null, null);
            Company resultado = companyService.update(1L, dto);

            Assertions.assertEquals(TagColor.GREEN, resultado.getColor());
            Assertions.assertEquals("Rede de clínicas", resultado.getDescription());
            Assertions.assertEquals("Saúde", resultado.getSegment());
            Assertions.assertEquals("marina@cliente.com", resultado.getContactEmail());
            Assertions.assertNull(resultado.getWebsite());
        }
    }

    @Nested
    @DisplayName("Logo da empresa")
    class LogoTests {

        private final byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

        @Test
        @DisplayName("Deve salvar a logo PNG e registrar a data de envio")
        void deveSalvarLogo() throws Exception {
            Company empresa = buildCompany(1L, "Tech", "tech");
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(logoRepository.findByCompanyId(1L)).thenReturn(Optional.empty());
            Mockito.when(companyRepository.save(Mockito.any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.uploadLogo(1L, new MockMultipartFile("file", "logo.png", "image/png", png));

            ArgumentCaptor<CompanyLogo> logo = ArgumentCaptor.forClass(CompanyLogo.class);
            Mockito.verify(logoRepository).save(logo.capture());
            Assertions.assertEquals("image/png", logo.getValue().getContentType());
            Assertions.assertNotNull(resultado.getLogoUpdatedAt());
        }

        @Test
        @DisplayName("Deve recusar arquivo que diz ser imagem mas não é (ex.: SVG)")
        void deveRecusarFormatoInvalido() {
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L, "Tech", "tech")));
            byte[] svg = "<svg onload=alert(1)></svg>".getBytes();

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> companyService.uploadLogo(1L, new MockMultipartFile("file", "logo.png", "image/png", svg)));
            Mockito.verify(logoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Deve recusar logo acima de 2 MB")
        void deveRecusarLogoGrande() {
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L, "Tech", "tech")));
            byte[] grande = new byte[2 * 1024 * 1024 + 1];

            Assertions.assertThrows(BusinessRuleException.class,
                    () -> companyService.uploadLogo(1L, new MockMultipartFile("file", "logo.png", "image/png", grande)));
        }

        @Test
        @DisplayName("Deve reconhecer JPG e WEBP pelo conteúdo")
        void deveReconhecerFormatos() {
            Assertions.assertEquals("image/jpeg", CompanyService.detectImageType(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}));
            Assertions.assertEquals("image/webp", CompanyService.detectImageType("RIFF0000WEBPVP8 ".getBytes()));
            Assertions.assertNull(CompanyService.detectImageType("GIF89a".getBytes()));
        }

        @Test
        @DisplayName("Deve remover a logo e limpar a data")
        void deveRemoverLogo() {
            Company empresa = buildCompany(1L, "Tech", "tech");
            empresa.setLogoUpdatedAt(java.time.LocalDateTime.now());
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(empresa));
            Mockito.when(companyRepository.save(Mockito.any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

            Company resultado = companyService.deleteLogo(1L);

            Mockito.verify(logoRepository).deleteByCompanyId(1L);
            Assertions.assertNull(resultado.getLogoUpdatedAt());
        }
    }
}
