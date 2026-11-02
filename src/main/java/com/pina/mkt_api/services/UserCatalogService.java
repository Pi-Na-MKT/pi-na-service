package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.CatalogItem;
import com.pina.mkt_api.entities.JobTitle;
import com.pina.mkt_api.entities.Sector;
import com.pina.mkt_api.entities.Seniority;
import com.pina.mkt_api.enums.UserCatalog;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.CatalogItemRepository;
import com.pina.mkt_api.repositories.JobTitleRepository;
import com.pina.mkt_api.repositories.SectorRepository;
import com.pina.mkt_api.repositories.SeniorityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// Regras dos cadastros de cargo, senioridade e setor. As três tabelas têm a mesma estrutura,
// então um único serviço atende as três, escolhendo o repositório pelo UserCatalog.
@Service
public class UserCatalogService {

    private final Map<UserCatalog, CatalogItemRepository<? extends CatalogItem>> repositories;
    private final Map<UserCatalog, Supplier<CatalogItem>> factories = Map.of(
            UserCatalog.JOB_TITLE, JobTitle::new,
            UserCatalog.SENIORITY, Seniority::new,
            UserCatalog.SECTOR,    Sector::new
    );

    public UserCatalogService(JobTitleRepository jobTitleRepository,
                              SeniorityRepository seniorityRepository,
                              SectorRepository sectorRepository) {
        this.repositories = Map.of(
                UserCatalog.JOB_TITLE, jobTitleRepository,
                UserCatalog.SENIORITY, seniorityRepository,
                UserCatalog.SECTOR,    sectorRepository
        );
    }

    public List<CatalogItem> findAll(UserCatalog catalog) {
        return new ArrayList<>(repository(catalog).findAllByOrderByIdAsc());
    }

    public CatalogItem findById(UserCatalog catalog, Long id) {
        return repository(catalog).findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(catalog.notFoundMessage()));
    }

    @Transactional
    public CatalogItem create(UserCatalog catalog, String name) {
        String normalized = normalize(name);
        ensureUniqueName(catalog, normalized, null);
        CatalogItem item = factories.get(catalog).get();
        item.setName(normalized);
        return repository(catalog).save(item);
    }

    // Renomear vale para todos os usuários que já têm o item, porque eles guardam o id.
    @Transactional
    public CatalogItem rename(UserCatalog catalog, Long id, String name) {
        CatalogItem item = findById(catalog, id);
        String normalized = normalize(name);
        ensureUniqueName(catalog, normalized, id);
        item.setName(normalized);
        return repository(catalog).save(item);
    }

    // Desativar não tira o item de quem já o tem; só deixa de aparecer para ser escolhido.
    @Transactional
    public CatalogItem setActive(UserCatalog catalog, Long id, boolean active) {
        CatalogItem item = findById(catalog, id);
        item.setActive(active);
        return repository(catalog).save(item);
    }

    // Item que o usuário vai receber. null remove o vínculo. Aceita item ativo ou o que o
    // usuário já tem (mesmo inativo), para salvar o perfil sem obrigar a trocar o cargo.
    @SuppressWarnings("unchecked")
    public <T extends CatalogItem> T resolveForUser(UserCatalog catalog, Long id, T current) {
        if (id == null) return null;
        if (current != null && id.equals(current.getId())) return current;
        CatalogItem item = findById(catalog, id);
        if (!item.getActive()) {
            throw new BusinessRuleException(catalog.inactiveMessage());
        }
        return (T) item;
    }

    // Usado na migração dos textos antigos: reaproveita o item de mesmo nome ou cria um novo.
    @Transactional
    public CatalogItem findOrCreate(UserCatalog catalog, String name) {
        String normalized = normalize(name);
        return repository(catalog).findByNameIgnoreCase(normalized)
                .map(CatalogItem.class::cast)
                .orElseGet(() -> create(catalog, normalized));
    }

    public boolean isEmpty(UserCatalog catalog) {
        return repository(catalog).count() == 0;
    }

    private void ensureUniqueName(UserCatalog catalog, String name, Long ignoreId) {
        boolean exists = repository(catalog).findByNameIgnoreCase(name)
                .filter(other -> ignoreId == null || !ignoreId.equals(other.getId()))
                .isPresent();
        if (exists) {
            throw new BusinessRuleException(catalog.duplicateMessage());
        }
    }

    private static String normalize(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Nome é obrigatório.");
        }
        return name.trim().replaceAll("\\s+", " ");
    }

    // Os repositórios são de tipos diferentes (JobTitle, Seniority, Sector); todos guardam
    // CatalogItem, então a conversão é segura.
    @SuppressWarnings("unchecked")
    private CatalogItemRepository<CatalogItem> repository(UserCatalog catalog) {
        return (CatalogItemRepository<CatalogItem>) repositories.get(catalog);
    }
}
