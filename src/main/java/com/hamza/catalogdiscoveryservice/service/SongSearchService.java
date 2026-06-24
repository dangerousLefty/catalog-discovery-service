package com.hamza.catalogdiscoveryservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class SongSearchService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String endpoint;
    private final String username;
    private final String password;
    private final String indexName;

    public SongSearchService(
            ObjectMapper objectMapper,
            @Value("${opensearch.endpoint}") String endpoint,
            @Value("${opensearch.username}") String username,
            @Value("${opensearch.password}") String password,
            @Value("${opensearch.index-name}") String indexName
    ) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
        this.endpoint = endpoint;
        this.username = username;
        this.password = password;
        this.indexName = indexName;
    }

    public List<JsonNode> findByAuthorId(String authorId) {
        String query = """
                {
                  "query": {
                    "term": {
                      "authorId": "%s"
                    }
                  }
                }
                """.formatted(authorId);

        return executeSearch(query);
    }

    public List<JsonNode> findLatestSongs() {
        String query = """
                {
                  "query": {
                    "match_all": {}
                  },
                  "sort": [
                    {
                      "releaseDate": {
                        "order": "desc"
                      }
                    }
                  ]
                }
                """;

        return executeSearch(query);
    }

    public List<JsonNode> findByReleaseDateRange(String from, String to) {
        String query = """
                {
                  "query": {
                    "range": {
                      "releaseDate": {
                        "gte": "%s",
                        "lte": "%s"
                      }
                    }
                  },
                  "sort": [
                    {
                      "releaseDate": {
                        "order": "desc"
                      }
                    }
                  ]
                }
                """.formatted(from, to);

        return executeSearch(query);
    }

    private List<JsonNode> executeSearch(String queryJson) {
        try {
            String url = "https://" + endpoint + "/" + indexName + "/_search";

            String auth = username + ":" + password;
            String encodedAuth = Base64.getEncoder()
                    .encodeToString(auth.getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Basic " + encodedAuth)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(queryJson))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException(
                        "OpenSearch query failed. Status: " + response.statusCode()
                                + ", Body: " + response.body()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode hits = root.get("hits").get("hits");

            List<JsonNode> results = new ArrayList<>();

            for (JsonNode hit : hits) {
                results.add(hit.get("_source"));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException("Failed to search songs in OpenSearch", e);
        }
    }
}