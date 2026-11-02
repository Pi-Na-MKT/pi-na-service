package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    // Listagem do ADMIN. O termo de busca já chega em minúsculas ("" traz todos) e procura
    // no nome, no e-mail e no cargo. companyId null = todas as empresas.
    @Query("""
            SELECT u FROM User u LEFT JOIN u.jobTitle jt
            WHERE (:includeInactive = true OR u.isActive = true)
              AND (:companyId IS NULL OR EXISTS (SELECT b FROM Board b JOIN b.users m
                                                 WHERE b.company.id = :companyId AND m = u))
              AND (LOWER(u.name) LIKE CONCAT('%', :search, '%')
                   OR LOWER(u.email) LIKE CONCAT('%', :search, '%')
                   OR LOWER(jt.name) LIKE CONCAT('%', :search, '%'))
            """)
    Page<User> search(@Param("search") String search,
                      @Param("companyId") Long companyId,
                      @Param("includeInactive") boolean includeInactive,
                      Pageable pageable);

    // Listagem dos demais: só usuários ativos que participam de algum board junto com quem pesquisa.
    // EXISTS no lugar de JOIN + DISTINCT: assim a ordenação do Pageable
    // é aplicada direto em "u" e a contagem de páginas não duplica usuários.
    @Query("""
            SELECT u FROM User u LEFT JOIN u.jobTitle jt
            WHERE u.isActive = true
              AND EXISTS (SELECT b FROM Board b JOIN b.users me JOIN b.users member
                          WHERE me.email = :email AND member = u)
              AND (:companyId IS NULL OR EXISTS (SELECT b FROM Board b JOIN b.users m
                                                 WHERE b.company.id = :companyId AND m = u))
              AND (LOWER(u.name) LIKE CONCAT('%', :search, '%')
                   OR LOWER(u.email) LIKE CONCAT('%', :search, '%')
                   OR LOWER(jt.name) LIKE CONCAT('%', :search, '%'))
            """)
    Page<User> searchMembersInSharedBoards(@Param("email") String email,
                                           @Param("search") String search,
                                           @Param("companyId") Long companyId,
                                           Pageable pageable);

    long countByIsActiveTrue();

    @Query("""
            SELECT COUNT(u) FROM User u
            WHERE u.isActive = true
              AND EXISTS (SELECT b FROM Board b JOIN b.users me JOIN b.users member
                          WHERE me.email = :email AND member = u)
            """)
    long countMembersInSharedBoards(@Param("email") String email);

    @Query("""
            SELECT COUNT(b) > 0 FROM Board b JOIN b.users me JOIN b.users member
            WHERE me.email = :email AND member.id = :userId
            """)
    boolean sharesBoardWith(@Param("email") String email, @Param("userId") Long userId);

    // E-mails gravados antes de o cadastro passar para minúsculas.
    @Query("SELECT u FROM User u WHERE u.email <> LOWER(u.email)")
    List<User> findWithUppercaseEmail();

    // Usuários que ainda têm cargo ou senioridade no formato antigo (texto livre).
    @Query("SELECT u FROM User u WHERE u.legacyJobTitle IS NOT NULL OR u.legacySeniority IS NOT NULL")
    List<User> findWithLegacyCatalogValues();
}
