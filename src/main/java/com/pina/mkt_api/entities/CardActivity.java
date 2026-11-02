package com.pina.mkt_api.entities;

import com.pina.mkt_api.enums.ActivityType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// Registro do histórico do card ("moveu o card para Em andamento", "adicionou a tag Campanha").
@Entity
@Table(name = "CARD_ACTIVITY")
public class CardActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ActivityType type;

    // Texto de apoio da ação: nome da coluna, da pessoa ou da tag. Fica gravado como texto
    // para o histórico continuar legível mesmo se a coluna ou a tag forem renomeadas ou excluídas.
    @Column(length = 255)
    private String detail;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "card_id")
    private Card card;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ActivityType getType() { return type; }
    public void setType(ActivityType type) { this.type = type; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Card getCard() { return card; }
    public void setCard(Card card) { this.card = card; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
