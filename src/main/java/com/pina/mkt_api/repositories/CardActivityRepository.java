package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.CardActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardActivityRepository extends JpaRepository<CardActivity, Long> {

    List<CardActivity> findByCardIdOrderByCreatedAtDesc(Long cardId);
}
