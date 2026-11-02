package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.CardComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardCommentRepository extends JpaRepository<CardComment, Long> {

    List<CardComment> findByCardIdOrderByCreatedAtDesc(Long cardId);
}
