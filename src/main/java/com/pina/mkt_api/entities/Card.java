package com.pina.mkt_api.entities;

import com.pina.mkt_api.enums.Priority;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "CARD")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    private Integer position;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "completed")
    private Boolean completed = false;

    @Column(name = "google_calendar_event_id")
    private String googleCalendarEventId;

    // true quando a publicação na fila falhou; CalendarPublishRetryJob tenta de novo.
    @Column(name = "calendar_sync_pending")
    private Boolean calendarSyncPending = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ManyToOne
    @JoinColumn(name = "Column_id")
    private BoardColumn column;

    @ManyToMany
    @JoinTable(
            name = "USER_CARD",
            joinColumns = @JoinColumn(name = "card_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private List<User> assignedUsers;

    @ManyToMany
    @JoinTable(
            name = "CARD_TAG",
            joinColumns = @JoinColumn(name = "card_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private List<Tag> tags;

    // Ao excluir o card, os comentários e o histórico dele são excluídos junto.
    @OneToMany(mappedBy = "card", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CardComment> comments;

    @OneToMany(mappedBy = "card", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CardActivity> activities;

    // Quantidade de comentários calculada pelo banco, para o board mostrar o contador
    // sem carregar a lista de comentários de cada card.
    @Formula("(SELECT COUNT(*) FROM card_comment cc WHERE cc.card_id = id)")
    private Integer commentCount;

    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }
    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Integer getPosition() {
        return position;
    }
    public void setPosition(Integer position) {
        this.position = position;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }
    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }

    public Boolean getIsActive() {
        return isActive;
    }
    public void setIsActive(Boolean active) {
        isActive = active;
    }

    public Boolean getCompleted() {
        return completed;
    }
    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }

    public String getGoogleCalendarEventId() {
        return googleCalendarEventId;
    }
    public void setGoogleCalendarEventId(String googleCalendarEventId) {
        this.googleCalendarEventId = googleCalendarEventId;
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

    public BoardColumn getColumn() {
        return column;
    }
    public void setColumn(BoardColumn column) {
        this.column = column;
    }

    public List<User> getAssignedUsers() {
        return assignedUsers;
    }
    public void setAssignedUsers(List<User> assignedUsers) {
        this.assignedUsers = assignedUsers;
    }

    public List<Tag> getTags() {
        return tags;
    }
    public void setTags(List<Tag> tags) {
        this.tags = tags;
    }

    public List<CardComment> getComments() {
        return comments;
    }
    public void setComments(List<CardComment> comments) {
        this.comments = comments;
    }

    public List<CardActivity> getActivities() {
        return activities;
    }
    public void setActivities(List<CardActivity> activities) {
        this.activities = activities;
    }

    public Integer getCommentCount() {
        return commentCount;
    }
    public void setCommentCount(Integer commentCount) {
        this.commentCount = commentCount;
    }

    public Boolean getCalendarSyncPending() {
        return calendarSyncPending;
    }

    public void setCalendarSyncPending(Boolean calendarSyncPending) {
        this.calendarSyncPending = calendarSyncPending;
    }
}
