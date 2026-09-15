package com.example.chunkbench.evaluation;

import com.fasterxml.jackson.annotation.JsonProperty;

public class GroundTruthQuery {
    @JsonProperty("id")
    private String id;

    @JsonProperty("query")
    private String query;

    @JsonProperty("source_doc")
    private String sourceDoc;

    @JsonProperty("source_section")
    private String sourceSection;

    @JsonProperty("expected_snippet")
    private String expectedSnippet;

    public String getId() {
        return id;
    }

    public String getQuery() {
        return query;
    }

    public String getSourceDoc() {
        return sourceDoc;
    }

    public String getSourceSection() {
        return sourceSection;
    }

    public String getExpectedSnippet() {
        return expectedSnippet;
    }
}
