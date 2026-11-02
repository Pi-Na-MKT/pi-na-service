package com.pina.mkt_api.enums;

import com.pina.mkt_api.exceptions.ResourceNotFoundException;

import java.util.Arrays;

// Cadastros ligados ao usuário. "path" é o trecho da URL (/api/user-catalogs/{path});
// "label" e "feminine" montam as mensagens de erro ("Cargo não encontrado", "Senioridade não encontrada").
public enum UserCatalog {
    JOB_TITLE("job-titles", "Cargo", false),
    SENIORITY("seniorities", "Senioridade", true),
    SECTOR("sectors", "Setor", false);

    private final String path;
    private final String label;
    private final boolean feminine;

    UserCatalog(String path, String label, boolean feminine) {
        this.path = path;
        this.label = label;
        this.feminine = feminine;
    }

    public String getPath() { return path; }
    public String getLabel() { return label; }

    public String notFoundMessage() {
        return label + (feminine ? " não encontrada." : " não encontrado.");
    }

    public String duplicateMessage() {
        return "Já existe " + (feminine ? "uma " : "um ") + label.toLowerCase() + " com esse nome.";
    }

    public String inactiveMessage() {
        return label + (feminine ? " inativa não pode ser escolhida." : " inativo não pode ser escolhido.");
    }

    public static UserCatalog fromPath(String path) {
        return Arrays.stream(values())
                .filter(c -> c.path.equals(path))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cadastro não encontrado: " + path));
    }
}
