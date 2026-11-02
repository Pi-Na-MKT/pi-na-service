package com.pina.mkt_api.entities;

import jakarta.persistence.*;

// Foto de perfil do usuário. Fica numa tabela própria para que listar usuários não carregue as imagens.
@Entity
@Table(name = "USER_PHOTO")
public class UserPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(name = "file_data", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] fileData;

    @Column(name = "content_type", length = 50)
    private String contentType;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public byte[] getFileData() { return fileData; }
    public void setFileData(byte[] fileData) { this.fileData = fileData; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
