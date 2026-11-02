package com.pina.mkt_api.entities;

import jakarta.persistence.*;

// Base dos cadastros simples ligados ao usuário (cargo, senioridade e setor).
// Cada um tem a própria tabela; esta classe só reúne os campos em comum.
// Item inativo não pode ser escolhido de novo, mas quem já o tem continua com ele.
@MappedSuperclass
public abstract class CatalogItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false, unique = true)
    private String name;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    // Nome do item ou null, para montar as respostas sem repetir a checagem de nulo.
    public static String nameOf(CatalogItem item) {
        return item == null ? null : item.getName();
    }

    public static Long idOf(CatalogItem item) {
        return item == null ? null : item.getId();
    }
}
