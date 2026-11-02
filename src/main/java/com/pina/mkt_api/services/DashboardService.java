package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Card;
import com.pina.mkt_api.repositories.CardRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Dados do Dashboard. Antes, o front montava a lista de cards pedindo as colunas de cada board
// e os cards de cada coluna (cerca de 95 requisições); aqui sai tudo numa consulta.
@Service
public class DashboardService {

    private final CardRepository cardRepository;
    private final SecurityUtils securityUtils;

    public DashboardService(CardRepository cardRepository, SecurityUtils securityUtils) {
        this.cardRepository = cardRepository;
        this.securityUtils = securityUtils;
    }

    // ADMIN vê os cards de todas as empresas ativas; os demais, só os dos boards de que participam.
    @Transactional(readOnly = true)
    public List<Card> findCards(Long companyId) {
        String email = securityUtils.isAdmin() ? null : securityUtils.getAuthenticatedEmail();
        return cardRepository.findForDashboard(companyId, email);
    }
}
