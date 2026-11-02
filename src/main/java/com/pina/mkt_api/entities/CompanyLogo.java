package com.pina.mkt_api.entities;

import jakarta.persistence.*;

// Logo da empresa. Fica numa tabela própria para que listar empresas não carregue as imagens.
@Entity
@Table(name = "COMPANY_LOGO")
public class CompanyLogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(name = "file_data", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] fileData;

    @Column(name = "content_type", length = 50)
    private String contentType;

    @OneToOne
    @JoinColumn(name = "company_id", unique = true)
    private Company company;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public byte[] getFileData() { return fileData; }
    public void setFileData(byte[] fileData) { this.fileData = fileData; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
}
