package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.JobTitle;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Roda as consultas paginadas num H2 em memória para conferir filtro,
// ordenação e contagem de páginas (os testes de service usam mocks).
@DataJpaTest
@DisplayName("Testes das consultas paginadas do UserRepository")
class UserRepositoryTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private UserRepository userRepository;

    private static final Sort POR_NOME = Sort.by("name", "id");

    private final Map<String, JobTitle> cargos = new HashMap<>();
    private Company empresaA;

    @BeforeEach
    void setUp() {
        User eu     = persistUser("Eu", "eu@email.com", "Gestor", true);
        User ana    = persistUser("Ana", "ana@email.com", "Designer", true);
        User bruno  = persistUser("Bruno", "bruno@email.com", "Analista", true);
        persistUser("Carla", "carla@email.com", "Designer", false);
        persistUser("Daniel", "daniel@email.com", "Redator", true);

        empresaA = persistCompany("Empresa A");
        Company empresaB = persistCompany("Empresa B");

        // Ana está em dois boards com "eu": não pode aparecer duas vezes.
        persistBoard(empresaA, List.of(eu, ana, bruno));
        persistBoard(empresaB, List.of(eu, ana));
        em.flush();
    }

    private User persistUser(String name, String email, String jobTitle, boolean active) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword("x");
        user.setJobTitle(cargos.computeIfAbsent(jobTitle, this::persistJobTitle));
        user.setActive(active);
        return em.persist(user);
    }

    private JobTitle persistJobTitle(String name) {
        JobTitle cargo = new JobTitle();
        cargo.setName(name);
        return em.persist(cargo);
    }

    private Company persistCompany(String name) {
        Company company = new Company();
        company.setName(name);
        return em.persist(company);
    }

    private void persistBoard(Company company, List<User> users) {
        Board board = new Board();
        board.setName("Board");
        board.setCompany(company);
        board.setUsers(users);
        em.persist(board);
    }

    private List<String> nomes(Page<User> page) {
        return page.getContent().stream().map(User::getName).toList();
    }

    @Test
    @DisplayName("Deve paginar só usuários ativos, ordenados por nome")
    void devePaginarAtivos() {
        Page<User> primeira = userRepository.search("", null, false, PageRequest.of(0, 2, POR_NOME));
        Page<User> segunda  = userRepository.search("", null, false, PageRequest.of(1, 2, POR_NOME));

        Assertions.assertEquals(List.of("Ana", "Bruno"), nomes(primeira));
        Assertions.assertEquals(List.of("Daniel", "Eu"), nomes(segunda));
        Assertions.assertEquals(4, primeira.getTotalElements());
        Assertions.assertEquals(2, primeira.getTotalPages());
    }

    @Test
    @DisplayName("Com includeInactive, inclui os desativados")
    void deveIncluirInativos() {
        Page<User> resultado = userRepository.search("", null, true, PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of("Ana", "Bruno", "Carla", "Daniel", "Eu"), nomes(resultado));
    }

    @Test
    @DisplayName("Deve buscar por nome ou cargo")
    void deveBuscarPorNomeOuCargo() {
        Page<User> resultado = userRepository.search("ana", null, false, PageRequest.of(0, 10, POR_NOME));

        // "Ana" pelo nome e "Bruno" pelo cargo "Analista".
        Assertions.assertEquals(List.of("Ana", "Bruno"), nomes(resultado));
    }

    @Test
    @DisplayName("Deve buscar pelo e-mail")
    void deveBuscarPorEmail() {
        Page<User> resultado = userRepository.search("daniel@", null, false, PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of("Daniel"), nomes(resultado));
    }

    @Test
    @DisplayName("Deve filtrar pelos membros do board da empresa")
    void deveFiltrarPorEmpresa() {
        Page<User> resultado = userRepository.search("", empresaA.getId(), false, PageRequest.of(0, 10, POR_NOME));

        Assertions.assertEquals(List.of("Ana", "Bruno", "Eu"), nomes(resultado));
    }

    @Test
    @DisplayName("Deve listar membros de boards compartilhados sem repetir usuários")
    void deveListarMembrosSemRepetir() {
        Pageable pageable = PageRequest.of(0, 10, POR_NOME);

        Page<User> resultado = userRepository.searchMembersInSharedBoards("eu@email.com", "", null, pageable);

        Assertions.assertEquals(List.of("Ana", "Bruno", "Eu"), nomes(resultado));
        Assertions.assertEquals(3, resultado.getTotalElements());
        Assertions.assertEquals(3, userRepository.countMembersInSharedBoards("eu@email.com"));
    }

    @Test
    @DisplayName("Deve contar o total e os ativos")
    void deveContarAtivos() {
        Assertions.assertEquals(5, userRepository.count());
        Assertions.assertEquals(4, userRepository.countByIsActiveTrue());
    }
}
