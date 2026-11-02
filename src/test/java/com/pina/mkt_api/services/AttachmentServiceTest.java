package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Attachment;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.AttachmentRepository;
import com.pina.mkt_api.repositories.CompanyRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe AttachmentService")
class AttachmentServiceTest {

    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private AttachmentService attachmentService;

    private Company buildCompany(Long id) {
        Company company = new Company();
        company.setId(id);
        company.setName("Empresa " + id);
        return company;
    }

    private Attachment buildAttachment(Long id, Company company) {
        Attachment attachment = new Attachment();
        attachment.setId(id);
        attachment.setFileName("arquivo.pdf");
        attachment.setCompany(company);
        return attachment;
    }

    // Usuário comum; "membro" diz se ele participa de algum board da empresa 1.
    private void logarComoUsuario(boolean membro) {
        Mockito.when(securityUtils.isAdmin()).thenReturn(false);
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("u@e.com");
        Mockito.when(companyRepository.countBoardsInCompanyForUser(1L, "u@e.com")).thenReturn(membro ? 1L : 0L);
    }

    @Nested
    @DisplayName("Listar anexos de uma empresa")
    class FindByCompanyTests {

        @Test
        @DisplayName("Membro da empresa vê os anexos")
        void membroVeOsAnexos() {
            logarComoUsuario(true);
            Mockito.when(companyRepository.existsById(1L)).thenReturn(true);
            Attachment anexo = buildAttachment(10L, buildCompany(1L));
            Mockito.when(attachmentRepository.findByCompanyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(anexo));

            Assertions.assertEquals(List.of(anexo), attachmentService.findByCompany(1L));
        }

        @Test
        @DisplayName("Quem não participa da empresa recebe 404 e não vê os anexos")
        void naoMembroRecebe404() {
            logarComoUsuario(false);
            Mockito.when(companyRepository.existsById(1L)).thenReturn(true);

            Assertions.assertThrows(ResourceNotFoundException.class, () -> attachmentService.findByCompany(1L));
            Mockito.verify(attachmentRepository, Mockito.never()).findByCompanyIdOrderByCreatedAtDesc(Mockito.any());
        }

        @Test
        @DisplayName("ADMIN vê os anexos de qualquer empresa")
        void adminVeTudo() {
            Mockito.when(securityUtils.isAdmin()).thenReturn(true);
            Mockito.when(companyRepository.existsById(1L)).thenReturn(true);
            Mockito.when(attachmentRepository.findByCompanyIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

            Assertions.assertEquals(List.of(), attachmentService.findByCompany(1L));
            Mockito.verify(companyRepository, Mockito.never()).countBoardsInCompanyForUser(Mockito.any(), Mockito.any());
        }
    }

    @Nested
    @DisplayName("Baixar e excluir um anexo")
    class FindByIdTests {

        @Test
        @DisplayName("Membro da empresa consegue baixar o anexo")
        void membroBaixa() {
            logarComoUsuario(true);
            Attachment anexo = buildAttachment(10L, buildCompany(1L));
            Mockito.when(attachmentRepository.findById(10L)).thenReturn(Optional.of(anexo));

            Assertions.assertSame(anexo, attachmentService.findById(10L));
        }

        @Test
        @DisplayName("Quem não participa da empresa recebe 404 ao baixar")
        void naoMembroNaoBaixa() {
            logarComoUsuario(false);
            Mockito.when(attachmentRepository.findById(10L)).thenReturn(Optional.of(buildAttachment(10L, buildCompany(1L))));

            ResourceNotFoundException erro = Assertions.assertThrows(ResourceNotFoundException.class,
                    () -> attachmentService.findById(10L));
            Assertions.assertEquals("Anexo não encontrado", erro.getMessage());
        }

        @Test
        @DisplayName("Quem não participa da empresa não consegue excluir")
        void naoMembroNaoExclui() {
            logarComoUsuario(false);
            Mockito.when(attachmentRepository.findById(10L)).thenReturn(Optional.of(buildAttachment(10L, buildCompany(1L))));

            Assertions.assertThrows(ResourceNotFoundException.class, () -> attachmentService.delete(10L));
            Mockito.verify(attachmentRepository, Mockito.never()).delete(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Validação do arquivo enviado")
    class ValidacaoTests {

        @Test
        @DisplayName("Recusa tipo não permitido com mensagem clara, sem mostrar o MIME")
        void recusaTipoNaoPermitido() {
            MockMultipartFile exe = new MockMultipartFile("files", "programa.exe", "application/x-msdownload", new byte[]{1});

            BusinessRuleException erro = Assertions.assertThrows(BusinessRuleException.class, () -> attachmentService.upload(1L, exe));

            Assertions.assertEquals("O arquivo \"programa.exe\" não pode ser anexado. Envie PDF, imagens, Word, Excel, TXT ou CSV.", erro.getMessage());
            Mockito.verifyNoInteractions(attachmentRepository);
        }

        @Test
        @DisplayName("Recusa arquivo acima de 10 MB")
        void recusaArquivoGrande() {
            MockMultipartFile grande = new MockMultipartFile("files", "video.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1]);

            BusinessRuleException erro = Assertions.assertThrows(BusinessRuleException.class, () -> attachmentService.upload(1L, grande));

            Assertions.assertEquals("O arquivo \"video.pdf\" passa do limite de 10 MB.", erro.getMessage());
        }
    }

    @Nested
    @DisplayName("Enviar anexo")
    class UploadTests {

        @Test
        @DisplayName("Quem não participa da empresa não consegue enviar arquivo")
        void naoMembroNaoEnvia() {
            logarComoUsuario(false);
            Mockito.when(companyRepository.findById(1L)).thenReturn(Optional.of(buildCompany(1L)));
            MockMultipartFile arquivo = new MockMultipartFile("files", "a.pdf", "application/pdf", new byte[]{1, 2, 3});

            Assertions.assertThrows(ResourceNotFoundException.class, () -> attachmentService.upload(1L, arquivo));
            Mockito.verify(attachmentRepository, Mockito.never()).save(Mockito.any());
        }
    }
}
