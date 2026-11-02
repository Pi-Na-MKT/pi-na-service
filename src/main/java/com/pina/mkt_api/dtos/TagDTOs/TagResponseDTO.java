package com.pina.mkt_api.dtos.TagDTOs;

import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.enums.TagColor;

public record TagResponseDTO(
        Long id,
        String name,
        TagColor color
) {
    public static TagResponseDTO from(Tag tag) {
        return new TagResponseDTO(tag.getId(), tag.getName(), tag.getColor());
    }
}
