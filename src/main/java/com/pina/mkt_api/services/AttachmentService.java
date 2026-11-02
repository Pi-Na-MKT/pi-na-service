package com.pina.mkt_api.services;

import com.pina.mkt_api.dtos.AttachmentDTOs.AttachmentResponseDTO;
import com.pina.mkt_api.entities.Attachment;
import com.pina.mkt_api.entities.Company;
import com.pina.mkt_api.entities.User;
import com.pina.mkt_api.exceptions.BusinessRuleException;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.AttachmentRepository;
import com.pina.mkt_api.repositories.CompanyRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
public class AttachmentService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/webp", "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/plain", "text/csv");

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10MB

    private final AttachmentRepository attachmentRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public AttachmentService(AttachmentRepository attachmentRepository,
                             CompanyRepository companyRepository,
                             UserRepository userRepository,
                             SecurityUtils securityUtils) {
        this.attachmentRepository = attachmentRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    public Attachment upload(Long companyId, MultipartFile file) throws IOException {
        validateFile(file);

        Company company = companyRepository.findById(companyId)
                .filter(c -> canAccessCompany(c.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada"));

        User uploader = userRepository.findByEmail(securityUtils.getAuthenticatedEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        Attachment attachment = new Attachment();
        attachment.setFileName(StringUtils.getFilename(file.getOriginalFilename()));
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setFileData(file.getBytes());
        attachment.setCompany(company);
        attachment.setUploadedBy(uploader);

        return attachmentRepository.save(attachment);
    }

    // Valida tipo e tamanho do arquivo antes de persistir (OWASP A04 - Insecure Design).
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Arquivo vazio ou ausente.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BusinessRuleException("O arquivo \"" + file.getOriginalFilename() + "\" passa do limite de 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessRuleException("O arquivo \"" + file.getOriginalFilename()
                    + "\" não pode ser anexado. Envie PDF, imagens, Word, Excel, TXT ou CSV.");
        }
    }

    // Todos os anexos que a pessoa pode ver, sem o conteúdo dos arquivos.
    // ADMIN vê os de todas as empresas ativas; os demais, só das empresas de que participam.
    public List<AttachmentResponseDTO> findAllVisible() {
        String email = securityUtils.isAdmin() ? null : securityUtils.getAuthenticatedEmail();
        return attachmentRepository.findVisibleSummaries(email);
    }

    public List<Attachment> findByCompany(Long companyId) {
        if (!companyRepository.existsById(companyId) || !canAccessCompany(companyId)) {
            throw new ResourceNotFoundException("Empresa não encontrada");
        }
        return attachmentRepository.findByCompanyIdOrderByCreatedAtDesc(companyId);
    }

    public Attachment findById(Long id) {
        return attachmentRepository.findById(id)
                .filter(a -> canAccessCompany(a.getCompany().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Anexo não encontrado"));
    }

    public void delete(Long id) {
        attachmentRepository.delete(findById(id));
    }

    // Mesma regra de acesso das empresas (CompanyService.findById): ADMIN acessa todas; os demais,
    // só empresas com algum board de que participam. Sem acesso, a resposta é 404 (e não 403)
    // para não revelar que a empresa ou o anexo existem.
    private boolean canAccessCompany(Long companyId) {
        return securityUtils.isAdmin()
                || companyRepository.countBoardsInCompanyForUser(companyId, securityUtils.getAuthenticatedEmail()) > 0;
    }
}
