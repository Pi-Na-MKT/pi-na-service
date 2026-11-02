package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Attachment;
import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.CardComment;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

// Roda os scripts de database/ num H2 que imita o MySQL em Linux: nome de tabela diferencia
// maiúsculas e minúsculas. Protege contra consulta nativa ou @Formula com nome errado.
// Não substitui um teste em MySQL de verdade.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:mysqlcompat;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=FALSE;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=none"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("Testes de compatibilidade com os scripts do MySQL")
class MySqlCompatibilityTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TestEntityManager em;
    @Autowired
    private CardRepository cardRepository;
    @Autowired
    private BoardRepository boardRepository;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private org.springframework.transaction.support.TransactionTemplate transaction;

    @BeforeAll
    void criarBanco() throws IOException {
        for (String comando : comandosDoSchema()) {
            jdbc.execute(comando);
        }
        // O script de dados espera os papéis criados pelo backend ao subir.
        jdbc.update("INSERT INTO role (name, access_key) VALUES ('ADMIN', 'ROLE_ADMIN'), ('MANAGER', 'ROLE_MANAGER'), ('USER', 'ROLE_USER')");
        rodarDadosDeApresentacao();
    }

    // O H2 não aceita as opções de tabela do MySQL nem CREATE DATABASE/USE.
    private List<String> comandosDoSchema() throws IOException {
        String texto = Files.readString(Path.of("database/schema_mysql.sql"), StandardCharsets.UTF_8)
                .replaceAll("(?m)--.*$", "")
                .replaceAll("\\) ENGINE=[^;]*;", ");")
                .replaceAll("(?s)CREATE DATABASE.*?;", "")
                .replaceAll("USE pina;", "");
        return Arrays.stream(texto.split(";")).map(String::trim).filter(c -> !c.isEmpty()).toList();
    }

    // No arquivo de dados, cada comando fica numa linha.
    private void rodarDadosDeApresentacao() throws IOException {
        for (String linha : Files.readAllLines(Path.of("database/dados_apresentacao_mysql.sql"), StandardCharsets.UTF_8)) {
            String comando = linha.trim();
            if (comando.isEmpty() || comando.startsWith("--") || comando.equals("SET NAMES utf8mb4;")
                    || comando.equals("START TRANSACTION;") || comando.equals("COMMIT;")) {
                continue;
            }
            jdbc.execute(comando.substring(0, comando.length() - 1));
        }
    }

    private long contar(String tabela) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela, Long.class);
    }

    @Test
    @DisplayName("Os dados de apresentação entram nas tabelas do schema")
    void dadosDeApresentacao() {
        Assertions.assertEquals(20, contar("company"));
        Assertions.assertEquals(20, contar("board"));
        Assertions.assertEquals(80, contar("`column`"));
        Assertions.assertEquals(160, contar("card"));
        Assertions.assertEquals(6, contar("`user`"));
    }

    @Test
    @DisplayName("Os dados de apresentação podem ser carregados de novo sem duplicar")
    void dadosPodemSerRecarregados() throws IOException {
        rodarDadosDeApresentacao();

        Assertions.assertEquals(20, contar("company"));
        Assertions.assertEquals(160, contar("card"));
    }

    @Test
    @DisplayName("A contagem de comentários do card funciona com os nomes do schema")
    void contagemDeComentarios() {
        Long cardId = jdbc.queryForObject("SELECT MIN(card_id) FROM card_comment", Long.class);
        Long esperado = jdbc.queryForObject("SELECT COUNT(*) FROM card_comment WHERE card_id = ?", Long.class, cardId);

        Card card = cardRepository.findById(cardId).orElseThrow();

        Assertions.assertEquals(esperado.intValue(), card.getCommentCount());
    }

    @Test
    @DisplayName("As consultas nativas encontram as tabelas de vínculo")
    void consultasNativas() {
        transaction.executeWithoutResult(status -> {
            cardRepository.removeUserFromAllCards(106L);
            boardRepository.removeUserFromAllBoards(106L);
            tagRepository.removeTagFromAllCards(3001L);
            status.setRollbackOnly();
        });
    }

    @Test
    @DisplayName("A coluna de arquivo guarda mais que os 255 bytes de um tinyblob")
    void arquivoGrande() {
        byte[] arquivo = new byte[2 * 1024 * 1024];
        transaction.executeWithoutResult(status -> {
            Attachment anexo = new Attachment();
            anexo.setFileName("grande.pdf");
            anexo.setFileData(arquivo);
            anexo.setCompany(em.getEntityManager().getReference(Company.class, 101L));
            em.persistAndFlush(anexo);
            em.clear();

            Attachment salvo = em.find(Attachment.class, anexo.getId());
            Assertions.assertEquals(arquivo.length, salvo.getFileData().length);
            status.setRollbackOnly();
        });
    }

    @Test
    @DisplayName("As entidades leem usuário, board e comentário do schema")
    void leituraDasEntidades() {
        transaction.executeWithoutResult(status -> {
            Assertions.assertNotNull(em.find(User.class, 106L));
            Assertions.assertFalse(em.find(Board.class, 101L).getUsers().isEmpty());
            Long comentario = jdbc.queryForObject("SELECT MIN(id) FROM card_comment", Long.class);
            Assertions.assertNotNull(em.find(CardComment.class, comentario));
        });
    }
}
