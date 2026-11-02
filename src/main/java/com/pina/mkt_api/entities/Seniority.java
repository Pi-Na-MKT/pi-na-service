package com.pina.mkt_api.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Senioridade do usuário (ex.: Pleno). Campos em CatalogItem.
@Entity
@Table(name = "SENIORITY")
public class Seniority extends CatalogItem {
}
