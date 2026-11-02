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

import java.util.ArrayList;
import java.util.List;

// Roda as consultas de responsáveis num H2 em memória.
@DataJpaTest
@DisplayName("Testes das consultas de responsáveis dos cards")
class CardRepositoryAssigneesTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private CardRepository cardRepository;

    private User membro;
    private User exMembro;
    private Board board;

    @BeforeEach
    void setUp() {
        membro = persistUser("membro@email.com");
        exMembro = persistUser("ex@email.com");

        Company empresa = new Company();
        empresa.setName("Alpha");
        empresa.setSlug("alpha");
        em.persist(empresa);

        board = new Board();
        board.setName("Board Alpha");
        board.setCompany(empresa);
        board.setUsers(new ArrayList<>(List.of(membro)));
        em.persist(board);

        BoardColumn coluna = new BoardColumn();
        coluna.setName("A Fazer");
        coluna.setPosition(0);
        coluna.setBoard(board);
        em.persist(coluna);

        persistCard("Só com membro", coluna, List.of(membro));
        persistCard("Com ex-membro", coluna, List.of(membro, exMembro));
        persistCard("Sem responsável", coluna, List.of());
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

    private void persistCard(String title, BoardColumn coluna, List<User> responsaveis) {
        Card card = new Card();
        card.setTitle(title);
        card.setPosition(0);
        card.setColumn(coluna);
        card.setAssignedUsers(new ArrayList<>(responsaveis));
        em.persist(card);
    }

    @Test
    @DisplayName("Encontra só os cards do board que têm a pessoa como responsável")
    void encontraCardsDoResponsavel() {
        List<Card> cards = cardRepository.findByBoardIdAndAssignedUserIds(board.getId(), List.of(exMembro.getId()));

        Assertions.assertEquals(List.of("Com ex-membro"), cards.stream().map(Card::getTitle).toList());
    }

    @Test
    @DisplayName("Com mais de um usuário informado, o mesmo card não aparece duas vezes")
    void naoRepeteCard() {
        List<Card> cards = cardRepository.findByBoardIdAndAssignedUserIds(
                board.getId(), List.of(membro.getId(), exMembro.getId()));

        Assertions.assertEquals(2, cards.size());
    }

    @Test
    @DisplayName("Encontra os cards com responsável que não é membro do board")
    void encontraResponsavelForaDoBoard() {
        List<Card> cards = cardRepository.findWithAssigneesOutsideBoard();

        Assertions.assertEquals(List.of("Com ex-membro"), cards.stream().map(Card::getTitle).toList());
    }
}
