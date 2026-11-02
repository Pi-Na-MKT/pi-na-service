package com.pina.mkt_api.repositories;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

// Roda as consultas paginadas num H2 em memória para conferir filtro,
// ordenação e contagem de páginas (os testes de service usam mocks).
@DataJpaTest
@DisplayName("Testes das consultas paginadas do CompanyRepository")
class CompanyRepositoryTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private CompanyRepository companyRepository;

    private static final Sort POR_NOME = Sort.by("name", "id");

    private User eu;
    private Company alpha;
    private Company beta;

    @BeforeEach
    void setUp() {
        eu = new User();
        eu.setName("Eu");
        eu.setEmail("eu@email.com");
        eu.setPassword("x");
        em.persist(eu);

        alpha = persistCompany("Alpha", "alpha");
        beta  = persistCompany("Beta", "beta");
        persistCompany("Gama", "gama");

        // Os nomes dos boards estão em ordem inversa à das empresas, para
        // garantir que a ordenação usa o nome da empresa.
        persistBoard("Zeta", alpha);
        persistBoard("Aaa", beta);
        persistBoard("Bbb", beta);
        em.flush();
    }

    private Company persistCompany(String name, String slug) {
        Company company = new Company();
        company.setName(name);
        company.setSlug(slug);
        return em.persist(company);
    }

    private void persistBoard(String name, Company company) {
        Board board = new Board();
        board.setName(name);
        board.setCompany(company);
        board.setUsers(List.of(eu));
        em.persist(board);
    }

    private List<String> nomes(Page<Company> page) {
        return page.getContent().stream().map(Company::getName).toList();
    }

    @Test
    @DisplayName("Deve paginar todas as empresas, ordenadas por nome")
    void devePaginarTodas() {
        Page<Company> primeira = companyRepository.search("", false, PageRequest.of(0, 2, POR_NOME));

        Assertions.assertEquals(List.of("Alpha", "Beta"), nomes(primeira));
        Assertions.assertEquals(3, primeira.getTotalElements());
        Assertions.assertEquals(2, primeira.getTotalPages());
    }

    @Test
    @DisplayName("Deve usar o id para desempatar empresas com o mesmo nome")
    void deveDesempatarPeloId() {
        Company primeira = persistCompany("Mesmo Nome", "mesmo-1");
        Company segunda  = persistCompany("Mesmo Nome", "mesmo-2");
        em.flush();

        Page<Company> resultado = companyRepository.search("mesmo", false, PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of(primeira.getId(), segunda.getId()),
                resultado.getContent().stream().map(Company::getId).toList());
    }

    @Test
    @DisplayName("Deve listar só empresas com boards do usuário, sem repetir e ordenadas pelo nome da empresa")
    void deveListarAcessiveis() {
        Page<Company> resultado = companyRepository.searchAccessibleByUserEmail("eu@email.com", "", PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of("Alpha", "Beta"), nomes(resultado));
        Assertions.assertEquals(2, resultado.getTotalElements());
    }

    @Test
    @DisplayName("Deve filtrar as empresas acessíveis pelo nome")
    void deveFiltrarAcessiveis() {
        Page<Company> resultado = companyRepository.searchAccessibleByUserEmail("eu@email.com", "bet", PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of("Beta"), nomes(resultado));
    }

    @Test
    @DisplayName("Empresa desativada sai das listas, menos quando o ADMIN pede as inativas")
    void deveEsconderInativas() {
        beta.setIsActive(false);
        em.flush();

        Assertions.assertEquals(List.of("Alpha", "Gama"),
                nomes(companyRepository.search("", false, PageRequest.of(0, 10, POR_NOME))));
        Assertions.assertEquals(List.of("Alpha", "Beta", "Gama"),
                nomes(companyRepository.search("", true, PageRequest.of(0, 10, POR_NOME))));
        Assertions.assertEquals(List.of("Alpha"),
                nomes(companyRepository.searchAccessibleByUserEmail("eu@email.com", "", PageRequest.of(0, 10, POR_NOME))));
    }
}
