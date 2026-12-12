package com.fixflow.backend.society;

import com.fixflow.backend.exception.InvalidSearchQueryException;
import com.fixflow.backend.society.dto.SocietySearchResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SocietySearchServiceTest {

    @Mock
    private SocietyRepository societyRepository;

    @InjectMocks
    private SocietySearchService searchService;

    @Test
    void search_shouldTrimQueryAndReturnOnlyIdNameAndCity() {

        Society society = new Society("Green Valley Residency", "MH/PUN/2024/1234",
                "Plot 12, Baner Road", "Pune", "Maharashtra", "411045");

        when(societyRepository.findTop20ByNameContainingIgnoreCaseOrderByNameAsc("green"))
                .thenReturn(List.of(society));

        List<SocietySearchResult> result = searchService.search("  green  ");

        assertEquals(1, result.size());
        assertEquals("Green Valley Residency", result.get(0).name());
        assertEquals("Pune", result.get(0).city());
    }

    @Test
    void search_shouldRejectQueryShorterThanTwoCharacters() {

        assertThrows(InvalidSearchQueryException.class, () -> searchService.search("g"));
        assertThrows(InvalidSearchQueryException.class, () -> searchService.search("   "));
        assertThrows(InvalidSearchQueryException.class, () -> searchService.search(null));

        verifyNoInteractions(societyRepository);
    }
}