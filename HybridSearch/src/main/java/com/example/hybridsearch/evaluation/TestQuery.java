package com.example.hybridsearch.evaluation;

import com.fasterxml.jackson.annotation.JsonProperty;

public class TestQuery {

    @JsonProperty("id")
    private String id;

    @JsonProperty("query")
    private String query;

    @JsonProperty("expected_snippet")
    private String expectedSnippet;

    @JsonProperty("why_hybrid_should_win")
    private String whyHybridShouldWin; // your own note on why you expect hybrid > vector here

    public TestQuery() {
    }

    public String getId() { return id; }
    public String getQuery() { return query; }
    public String getExpectedSnippet() { return expectedSnippet; }
    public String getWhyHybridShouldWin() { return whyHybridShouldWin; }
}