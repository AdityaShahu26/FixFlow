package com.fixflow.backend.society.dto;

import com.fixflow.backend.society.Society;

public record SocietySearchResult(
        Long id,
        String name,
        String city
) {

    public static SocietySearchResult from(Society society) {
        return new SocietySearchResult(society.getId(), society.getName(), society.getCity());
    }
}