package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {

    boolean existsBySlug(String slug);

    // Listagem do ADMIN. O termo já chega em minúsculas ("" traz todas).
    // Empresas antigas podem ter is_active nulo: contam como ativas.
    @Query("""
            SELECT c FROM Company c
            WHERE LOWER(c.name) LIKE CONCAT('%', :search, '%')
              AND (:includeInactive = true OR c.isActive IS NULL OR c.isActive = true)
            """)
    Page<Company> search(@Param("search") String search,
                         @Param("includeInactive") boolean includeInactive,
                         Pageable pageable);

    // Listagem dos demais: só empresas ativas com board de que o usuário participa.
    @Query("""
            SELECT c FROM Company c
            WHERE LOWER(c.name) LIKE CONCAT('%', :search, '%')
              AND (c.isActive IS NULL OR c.isActive = true)
              AND EXISTS (SELECT b FROM Board b JOIN b.users u
                          WHERE b.company = c AND u.email = :email)
            """)
    Page<Company> searchAccessibleByUserEmail(@Param("email") String email,
                                              @Param("search") String search,
                                              Pageable pageable);

    @Query("SELECT COUNT(b) FROM Board b JOIN b.users u WHERE b.company.id = :companyId AND u.email = :email")
    long countBoardsInCompanyForUser(@Param("companyId") Long companyId, @Param("email") String email);
}
