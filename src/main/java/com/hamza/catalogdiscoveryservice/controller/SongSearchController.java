package com.hamza.catalogdiscoveryservice.controller;

import com.hamza.catalogdiscoveryservice.service.SongSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.List;

@RestController
public class SongSearchController {

    private final SongSearchService songSearchService;

    public SongSearchController(SongSearchService songSearchService) {
        this.songSearchService = songSearchService;
    }

    @GetMapping("/songs/search")
    public List<JsonNode> searchByAuthor(@RequestParam String authorId) {
        return songSearchService.findByAuthorId(authorId);
    }

    @GetMapping("/songs/latest")
    public List<JsonNode> latestSongs() {
        return songSearchService.findLatestSongs();
    }

    @GetMapping("/songs/search/date-range")
    public List<JsonNode> searchByDateRange(
            @RequestParam String from,
            @RequestParam String to
    ) {
        return songSearchService.findByReleaseDateRange(from, to);
    }
}