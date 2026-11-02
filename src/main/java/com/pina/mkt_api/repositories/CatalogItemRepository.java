package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.CatalogItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

// Consultas em comum dos cadastros de cargo, senioridade e setor.
// @NoRepositoryBean: o Spring cria só os repositórios concretos (JobTitleRepository etc.).
@NoRepositoryBean
public interface CatalogItemRepository<T extends CatalogItem> extends JpaRepository<T, Long> {

    // Ordem de criação, que é a ordem em que o administrador cadastrou.
    List<T> findAllByOrderByIdAsc();

    Optional<T> findByNameIgnoreCase(String name);
}
