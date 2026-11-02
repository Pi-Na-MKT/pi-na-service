package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.CompanyLogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CompanyLogoRepository extends JpaRepository<CompanyLogo, Long> {

    Optional<CompanyLogo> findByCompanyId(Long companyId);

    @Modifying
    @Query("DELETE FROM CompanyLogo l WHERE l.company.id = :companyId")
    void deleteByCompanyId(@Param("companyId") Long companyId);
}
