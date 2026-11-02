package com.pina.mkt_api.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Cargo do usuário (ex.: Analista de Projetos). Campos em CatalogItem.
@Entity
@Table(name = "JOB_TITLE")
public class JobTitle extends CatalogItem {
}
