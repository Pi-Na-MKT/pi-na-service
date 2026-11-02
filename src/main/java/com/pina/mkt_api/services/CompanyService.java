package com.pina.mkt_api.services;

import com.pina.mkt_api.dtos.CompanyDTOs.CompanyRequestDTO;
import com.pina.mkt_api.dtos.CompanyDTOs.CompanyUpdateDTO;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.CompanyLogo;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.CompanyLogoRepository;
import com.pina.mkt_api.repositories.CompanyRepository;
import com.pina.mkt_api.security.SecurityUtils;
import com.pina.mkt_api.utils.PaginationUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

@Service
public class CompanyService {

    private static final long MAX_LOGO_BYTES = 2L * 1024 * 1024; // 2MB

    private final CompanyRepository repository;
    private final CompanyLogoRepository logoRepository;
    private final SecurityUtils securityUtils;
    private final CalendarIntegration calendarIntegration;

    public CompanyService(CompanyRepository repository, CompanyLogoRepository logoRepository,
                          SecurityUtils securityUtils,
                          @org.springframework.beans.factory.annotation.Autowired(required = false)
                          CalendarIntegration calendarIntegration) {
        this.repository = repository;
        this.logoRepository = logoRepository;
        this.securityUtils = securityUtils;
        this.calendarIntegration = calendarIntegration;
    }

    public Company create(CompanyRequestDTO dto) {
        if (repository.existsBySlug(dto.slug())) {
            throw new BusinessRuleException("Já existe uma empresa cadastrada com este slug.");
        }

        Company company = new Company();
        company.setName(dto.name());
        company.setSlug(dto.slug());
        company.setIsActive(dto.active() != null ? dto.active() : true);

        return repository.save(company);
    }

    // Empresa desativada some das listas. Só o ADMIN pode pedir as inativas (includeInactive),
    // para encontrá-las e reativá-las.
    public Page<Company> findAll(String search, boolean includeInactive, int page, int size) {
        // O id desempata empresas com o mesmo nome, para a ordem não mudar entre páginas.
        Pageable pageable = PaginationUtils.pageRequest(page, size, Sort.by("name", "id"));
        String term = PaginationUtils.normalizeSearch(search);

        if (securityUtils.isAdmin()) {
            return repository.search(term, includeInactive, pageable);
        }
        return repository.searchAccessibleByUserEmail(securityUtils.getAuthenticatedEmail(), term, pageable);
    }

    // Desativar não apaga nada: board, cards e anexos continuam guardados para a reativação.
    public Company setActive(Long id, boolean active) {
        Company company = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada com o ID: " + id));
        company.setIsActive(active);
        return repository.save(company);
    }

    // ADMIN acessa todas; os demais, só empresas com board de que participam. Vale também
    // para as alterações do GESTOR (update, logo e calendário).
    public Company findById(Long id) {
        Company company = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada"));

        if (!securityUtils.isAdmin() &&
                repository.countBoardsInCompanyForUser(id, securityUtils.getAuthenticatedEmail()) == 0) {
            throw new ResourceNotFoundException("Empresa não encontrada");
        }

        return company;
    }

    public Company update(Long id, CompanyUpdateDTO dto) {
        Company company = findById(id);

        if (dto.slug() != null && !dto.slug().isBlank() && !company.getSlug().equals(dto.slug())) {
            if (repository.existsBySlug(dto.slug())) {
                throw new BusinessRuleException("Já existe outra empresa utilizando este slug.");
            }
            company.setSlug(dto.slug());
        }

        if (dto.name() != null && !dto.name().isBlank()) {
            company.setName(dto.name());
        }

        // Ativar e desativar é só do ADMIN (ver setActive); para o GESTOR o campo é ignorado.
        if (dto.active() != null && securityUtils.isAdmin()) {
            company.setIsActive(dto.active());
        }

        if (dto.color() != null) company.setColor(dto.color());
        if (dto.description() != null) company.setDescription(blankToNull(dto.description()));
        if (dto.segment() != null) company.setSegment(blankToNull(dto.segment()));
        if (dto.contactName() != null) company.setContactName(blankToNull(dto.contactName()));
        if (dto.contactEmail() != null) company.setContactEmail(blankToNull(dto.contactEmail()));
        if (dto.contactPhone() != null) company.setContactPhone(blankToNull(dto.contactPhone()));
        if (dto.website() != null) company.setWebsite(blankToNull(dto.website()));
        if (dto.instagram() != null) company.setInstagram(blankToNull(dto.instagram()));
        if (dto.linkedin() != null) company.setLinkedin(blankToNull(dto.linkedin()));

        return repository.save(company);
    }

    // Envia ou troca a logo. O tipo é conferido pelo conteúdo do arquivo, não pelo tipo informado
    // pelo navegador, que pode ser falsificado. SVG não é aceito porque pode conter scripts.
    @Transactional
    public Company uploadLogo(Long id, MultipartFile file) throws IOException {
        Company company = findById(id);

        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Selecione uma imagem para a logo.");
        }
        if (file.getSize() > MAX_LOGO_BYTES) {
            throw new BusinessRuleException("A logo deve ter no máximo 2 MB.");
        }
        byte[] data = file.getBytes();
        String contentType = detectImageType(data);
        if (contentType == null) {
            throw new BusinessRuleException("Formato de imagem não permitido. Use PNG, JPG ou WEBP.");
        }

        CompanyLogo logo = logoRepository.findByCompanyId(id).orElseGet(CompanyLogo::new);
        logo.setCompany(company);
        logo.setFileData(data);
        logo.setContentType(contentType);
        logoRepository.save(logo);

        company.setLogoUpdatedAt(LocalDateTime.now());
        return repository.save(company);
    }

    // Ver a logo segue o mesmo acesso de ver a empresa.
    public CompanyLogo findLogo(Long id) {
        findById(id);
        return logoRepository.findByCompanyId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Esta empresa não tem logo"));
    }

    @Transactional
    public Company deleteLogo(Long id) {
        Company company = findById(id);
        logoRepository.deleteByCompanyId(id);
        company.setLogoUpdatedAt(null);
        return repository.save(company);
    }

    // Reconhece PNG, JPG e WEBP pelos primeiros bytes do arquivo. Retorna null para qualquer outro formato.
    static String detectImageType(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "image/png";
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') return "image/webp";
        return null;
    }

    private static String blankToNull(String value) {
        return value.isBlank() ? null : value.trim();
    }

    public Company linkGoogleCalendar(Long id) {
        Company company = findById(id);

        if (company.getGoogleCalendarId() != null) {
            throw new BusinessRuleException("Esta empresa já possui um calendário vinculado no Google Calendar.");
        }

        if (calendarIntegration == null) {
            throw new BusinessRuleException("Integração com Google Calendar não está configurada.");
        }

        try {
            String calendarId = calendarIntegration.createCalendarForCompany(company.getName());
            company.setGoogleCalendarId(calendarId);
            return repository.save(company);
        } catch (Exception e) {
            throw new BusinessRuleException("Erro ao criar calendário no Google Calendar: " + e.getMessage());
        }
    }

    @Transactional
    public void delete(Long id) {
        Company company = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada com o ID: " + id));
        logoRepository.deleteByCompanyId(id);
        repository.delete(company);
    }
}
