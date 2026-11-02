package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.entities.CardActivity;
import com.pina.mkt_api.enums.ActivityType;
import com.pina.mkt_api.repositories.CardActivityRepository;
import com.pina.mkt_api.repositories.UserRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.stereotype.Service;

import java.util.List;

// Grava o histórico do card. A checagem de acesso fica no CardService, que é quem chama esta classe.
@Service
public class CardActivityService {

    private final CardActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public CardActivityService(CardActivityRepository activityRepository, UserRepository userRepository,
                               SecurityUtils securityUtils) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    // O autor da ação é o usuário autenticado na requisição.
    public void record(Card card, ActivityType type, String detail) {
        CardActivity activity = new CardActivity();
        activity.setCard(card);
        activity.setType(type);
        activity.setDetail(detail);
        activity.setUser(userRepository.findByEmail(securityUtils.getAuthenticatedEmail()).orElse(null));
        activityRepository.save(activity);
    }

    public List<CardActivity> findByCardId(Long cardId) {
        return activityRepository.findByCardIdOrderByCreatedAtDesc(cardId);
    }
}
