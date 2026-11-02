package com.pina.mkt_api.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "`USER`")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String name;

    @Column(length = 150, unique = true)
    private String email;

    @Column(length = 255)
    private String password;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    // A imagem fica em UserPhoto; aqui só a data, para o front saber se há foto e qual versão buscar.
    @Column(name = "photo_updated_at")
    private LocalDateTime photoUpdatedAt;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(length = 20)
    private String phone;

    // Cargo, senioridade e setor vêm dos cadastros mantidos pelo ADMIN (ver CatalogItem).
    @ManyToOne
    @JoinColumn(name = "job_title_id")
    private JobTitle jobTitle;

    @ManyToOne
    @JoinColumn(name = "seniority_id")
    private Seniority seniority;

    @ManyToOne
    @JoinColumn(name = "sector_id")
    private Sector sector;

    // Colunas antigas, de quando cargo e senioridade eram texto livre. Só a migração
    // (UserCatalogMigrationService) lê e limpa esses valores; ficam vazias depois dela.
    @Column(name = "job_title")
    private String legacyJobTitle;

    @Column(name = "seniority")
    private String legacySeniority;

    @Column(columnDefinition = "TEXT")
    private String responsibility;

    @Column(length = 500)
    private String bio;

    @Column(length = 255)
    private String linkedin;

    @ManyToOne
    @JoinColumn(name = "Role_id")
    private Role role;

    @ManyToMany(mappedBy = "users")
    private List<Board> boards;

    @ManyToMany(mappedBy = "assignedUsers")
    private List<Card> cards;

    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public LocalDateTime getPhotoUpdatedAt() { return photoUpdatedAt; }
    public void setPhotoUpdatedAt(LocalDateTime photoUpdatedAt) { this.photoUpdatedAt = photoUpdatedAt; }

    public Boolean getActive() {
        return isActive;
    }
    public void setActive(Boolean active) {
        isActive = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getPhone() {
        return phone;
    }
    public void setPhone(String phone) {
        this.phone = phone;
    }

    public JobTitle getJobTitle() { return jobTitle; }
    public void setJobTitle(JobTitle jobTitle) { this.jobTitle = jobTitle; }

    public Seniority getSeniority() { return seniority; }
    public void setSeniority(Seniority seniority) { this.seniority = seniority; }

    public Sector getSector() { return sector; }
    public void setSector(Sector sector) { this.sector = sector; }

    public String getLegacyJobTitle() { return legacyJobTitle; }
    public void setLegacyJobTitle(String legacyJobTitle) { this.legacyJobTitle = legacyJobTitle; }

    public String getLegacySeniority() { return legacySeniority; }
    public void setLegacySeniority(String legacySeniority) { this.legacySeniority = legacySeniority; }

    public String getResponsibility() {
        return responsibility;
    }
    public void setResponsibility(String responsibility) {
        this.responsibility = responsibility;
    }

    public String getBio() {
        return bio;
    }
    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getLinkedin() {
        return linkedin;
    }
    public void setLinkedin(String linkedin) {
        this.linkedin = linkedin;
    }

    public Role getRole() {
        return role;
    }
    public void setRole(Role role) {
        this.role = role;
    }

    public List<Board> getBoards() {
        return boards;
    }
    public void setBoards(List<Board> boards) {
        this.boards = boards;
    }

    public List<Card> getCards() {
        return cards;
    }
    public void setCards(List<Card> cards) {
        this.cards = cards;
    }
}