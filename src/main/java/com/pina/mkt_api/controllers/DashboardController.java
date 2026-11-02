package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.CardDTOs.DashboardCardDTO;
import com.pina.mkt_api.services.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "8 - Dashboard", description = "Dados agregados para o Dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/cards")
    @Operation(summary = "Cards do Dashboard",
            description = "Cards ativos das empresas ativas, cada um com a empresa. ADMIN vê todos; os demais, só os boards de que participam.")
    public ResponseEntity<List<DashboardCardDTO>> getCards(
            @Parameter(description = "Só os cards desta empresa (opcional)") @RequestParam(required = false) Long companyId) {
        return ResponseEntity.ok(service.findCards(companyId).stream().map(DashboardCardDTO::from).toList());
    }
}
