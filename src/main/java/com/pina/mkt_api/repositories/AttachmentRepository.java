package com.pina.mkt_api.repositories;

import com.pina.mkt_api.dtos.AttachmentDTOs.AttachmentResponseDTO;
import com.pina.mkt_api.entities.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByCompanyIdOrderByCreatedAtDesc(Long companyId);

    // Anexos de todas as empresas ativas numa consulta só, para a tela de Anexos.
    // Monta o DTO direto na consulta ("SELECT new ..."): assim o conteúdo do arquivo (file_data)
    // não é carregado só para mostrar nome e tamanho.
    // email null = ADMIN (vê tudo); com email, só empresas com board de que a pessoa participa.
    @Query("""
            SELECT new com.pina.mkt_api.dtos.AttachmentDTOs.AttachmentResponseDTO(
                       a.id, a.fileName, a.fileSize, a.contentType, c.id, u.name, a.createdAt)
            FROM Attachment a
              JOIN a.company c
              LEFT JOIN a.uploadedBy u
            WHERE (c.isActive IS NULL OR c.isActive = true)
              AND (:email IS NULL OR EXISTS (SELECT b FROM Board b JOIN b.users m
                                             WHERE b.company = c AND m.email = :email))
            ORDER BY a.createdAt DESC
            """)
    List<AttachmentResponseDTO> findVisibleSummaries(@Param("email") String email);
}
