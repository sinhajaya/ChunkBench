package com.example.rerank.eval;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** One entry of ground_truth.json: a question and the exact source sentence that answers it. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GroundTruthQuery(
        String id,
        @JsonProperty("query") String query,
        @JsonProperty("expected_snippet") String expectedSnippet) {
}
