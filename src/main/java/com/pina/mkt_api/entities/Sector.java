package com.pina.mkt_api.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Setor do usuário (ex.: Marketing). Campos em CatalogItem.
@Entity
@Table(name = "SECTOR")
public class Sector extends CatalogItem {
}
