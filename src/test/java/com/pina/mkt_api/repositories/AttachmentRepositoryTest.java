package com.pina.mkt_api.repositories;

import com.pina.mkt_api.dtos.AttachmentDTOs.AttachmentResponseDTO;
import com.pina.mkt_api.entities.Attachment;
import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

// Roda a listagem geral de anexos num H2 em memória: empresa ativa e acesso por membro do board.
@DataJpaTest
@DisplayName("Testes da listagem geral de anexos")
class AttachmentRepositoryTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private AttachmentRepository attachmentRepository;

    private Company alpha;

    @BeforeEach
    void setUp() {
        User eu = persistUser("eu@email.com");

        alpha = persistCompany("Alpha", "alpha", true);
        Company beta = persistCompany("Beta", "beta", true);
        Company desativada = persistCompany("Desativada", "desativada", false);

        persistBoard(alpha, List.of(eu));
        persistBoard(beta, List.of());

        persistAttachment("contrato.pdf", alpha, eu);
        persistAttachment("logo.png", beta, null);
        persistAttachment("antigo.pdf", desativada, eu);
        em.flush();
    }

    private User persistUser(String email) {
        User user = new User();
        user.setName("Eu");
        user.setEmail(email);
        user.setPassword("x");
        return em.persist(user);
    }

    private Company persistCompany(String name, String slug, boolean active) {
        Company company = new Company();
        company.setName(name);
        company.setSlug(slug);
        company.setIsActive(active);
        return em.persist(company);
    }

    private void persistBoard(Company company, List<User> users) {
        Board board = new Board();
        board.setName("Board");
        board.setCompany(company);
        board.setUsers(users);
        em.persist(board);
    }

    private void persistAttachment(String name, Company company, User uploader) {
        Attachment attachment = new Attachment();
        attachment.setFileName(name);
        attachment.setFileData(new byte[]{1});
        attachment.setCompany(company);
        attachment.setUploadedBy(uploader);
        em.persist(attachment);
    }

    private List<String> nomes(List<AttachmentResponseDTO> anexos) {
        return anexos.stream().map(AttachmentResponseDTO::fileName).sorted().toList();
    }

    @Test
    @DisplayName("ADMIN (sem email) vê os anexos das empresas ativas, com empresa e autor")
    void adminVeEmpresasAtivas() {
        List<AttachmentResponseDTO> anexos = attachmentRepository.findVisibleSummaries(null);

        Assertions.assertEquals(List.of("contrato.pdf", "logo.png"), nomes(anexos));
        AttachmentResponseDTO contrato = anexos.stream().filter(a -> a.fileName().equals("contrato.pdf")).findFirst().orElseThrow();
        Assertions.assertEquals(alpha.getId(), contrato.companyId());
        Assertions.assertEquals("Eu", contrato.uploadedByName());
    }

    @Test
    @DisplayName("Quem não é ADMIN só vê os anexos das empresas de que participa")
    void membroSoVeSuasEmpresas() {
        Assertions.assertEquals(List.of("contrato.pdf"), nomes(attachmentRepository.findVisibleSummaries("eu@email.com")));
        Assertions.assertEquals(List.of(), nomes(attachmentRepository.findVisibleSummaries("ninguem@email.com")));
    }
}
