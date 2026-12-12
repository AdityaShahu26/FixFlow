package com.fixflow.backend.society;

import com.fixflow.backend.society.dto.SocietySearchResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/search")
public class SocietySearchController {

    private final SocietySearchService searchService;

    public SocietySearchController(SocietySearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public ResponseEntity<List<SocietySearchResult>> search(
            @RequestParam(defaultValue = "") String name) {

        return ResponseEntity.ok(searchService.search(name));
    }
}