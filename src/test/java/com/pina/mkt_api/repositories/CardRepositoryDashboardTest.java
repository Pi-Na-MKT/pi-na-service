package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.BoardColumn;
import com.pina.mkt_api.entities.Card;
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

// Roda a consulta do Dashboard num H2 em memória: filtros de card ativo, empresa ativa,
// empresa escolhida e acesso por membro do board.
@DataJpaTest
@DisplayName("Testes da consulta de cards do Dashboard")
class CardRepositoryDashboardTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private CardRepository cardRepository;

    private Company alpha;

    @BeforeEach
    void setUp() {
        User eu = persistUser("eu@email.com");
        User outro = persistUser("outro@email.com");

        alpha = persistCompany("Alpha", "alpha", true);
        Company beta = persistCompany("Beta", "beta", true);
        Company desativada = persistCompany("Desativada", "desativada", false);

        BoardColumn colunaAlpha = persistColumn(persistBoard(alpha, List.of(eu)));
        BoardColumn colunaBeta = persistColumn(persistBoard(beta, List.of(outro)));
        BoardColumn colunaDesativada = persistColumn(persistBoard(desativada, List.of(eu)));

        persistCard("Alpha ativo", colunaAlpha, true, List.of(eu, outro));
        persistCard("Alpha inativo", colunaAlpha, false, List.of());
        persistCard("Beta ativo", colunaBeta, true, List.of());
        persistCard("Da empresa desativada", colunaDesativada, true, List.of());
        em.flush();
        em.clear();
    }

    private User persistUser(String email) {
        User user = new User();
        user.setName(email);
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

    private Board persistBoard(Company company, List<User> users) {
        Board board = new Board();
        board.setName("Board " + company.getName());
        board.setCompany(company);
        board.setUsers(users);
        return em.persist(board);
    }

    private BoardColumn persistColumn(Board board) {
        BoardColumn column = new BoardColumn();
        column.setName("A Fazer");
        column.setPosition(0);
        column.setBoard(board);
        return em.persist(column);
    }

    private void persistCard(String title, BoardColumn column, boolean active, List<User> assigned) {
        Card card = new Card();
        card.setTitle(title);
        card.setColumn(column);
        card.setIsActive(active);
        card.setAssignedUsers(assigned);
        em.persist(card);
    }

    private List<String> titulos(List<Card> cards) {
        return cards.stream().map(Card::getTitle).sorted().toList();
    }

    @Test
    @DisplayName("ADMIN (sem email) recebe os cards ativos das empresas ativas, com empresa e responsáveis")
    void adminVeTudoQueEstaAtivo() {
        List<Card> cards = cardRepository.findForDashboard(null, null);

        Assertions.assertEquals(List.of("Alpha ativo", "Beta ativo"), titulos(cards));
        Card alphaAtivo = cards.stream().filter(c -> c.getTitle().equals("Alpha ativo")).findFirst().orElseThrow();
        Assertions.assertEquals("Alpha", alphaAtivo.getColumn().getBoard().getCompany().getName());
        Assertions.assertEquals(2, alphaAtivo.getAssignedUsers().size());
    }

    @Test
    @DisplayName("Filtra pela empresa escolhida")
    void filtraPorEmpresa() {
        Assertions.assertEquals(List.of("Alpha ativo"), titulos(cardRepository.findForDashboard(alpha.getId(), null)));
    }

    @Test
    @DisplayName("Quem não é ADMIN só vê os boards de que participa")
    void membroSoVeSeusBoards() {
        Assertions.assertEquals(List.of("Alpha ativo"), titulos(cardRepository.findForDashboard(null, "eu@email.com")));
        Assertions.assertEquals(List.of("Beta ativo"), titulos(cardRepository.findForDashboard(null, "outro@email.com")));
    }
}
