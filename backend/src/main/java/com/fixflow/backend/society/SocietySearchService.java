package com.fixflow.backend.society;

import com.fixflow.backend.exception.InvalidSearchQueryException;
import com.fixflow.backend.society.dto.SocietySearchResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SocietySearchService {

    private static final int MIN_QUERY_LENGTH = 2;

    private final SocietyRepository societyRepository;

    public SocietySearchService(SocietyRepository societyRepository) {
        this.societyRepository = societyRepository;
    }

    @Transactional(readOnly = true)
    public List<SocietySearchResult> search(String name) {

        String query = name == null ? "" : name.trim();

        if (query.length() < MIN_QUERY_LENGTH) {
            throw new InvalidSearchQueryException(
                    "Search text must be at least " + MIN_QUERY_LENGTH + " characters");
        }

        return societyRepository.findTop20ByNameContainingIgnoreCaseOrderByNameAsc(query)
                .stream()
                .map(SocietySearchResult::from)
                .toList();
    }
}