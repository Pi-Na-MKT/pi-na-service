package com.pina.mkt_api.utils;

import com.pina.mkt_api.exceptions.BusinessRuleException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PaginationUtils {
    public static final int MAX_PAGE_SIZE = 50;

    private PaginationUtils() {
    }

    public static Pageable pageRequest(int page, int size, Sort sort) {
        if (page < 0) {
            throw new BusinessRuleException("O número da página não pode ser negativo.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessRuleException("O tamanho da página deve estar entre 1 e " + MAX_PAGE_SIZE + ".");
        }
        return PageRequest.of(page, size, sort);
    }
    
    public static String normalizeSearch(String search) {
        return search == null ? "" : search.trim().toLowerCase();
    }
}
