package com.example.chunkbench.evaluation;

import com.example.chunkbench.chunking.ParentDocumentChunker;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes recall@k for a single strategy's vector store against a fixed
 * ground-truth query set. "Recall" here means: did the expected snippet
 * text appear inside any of the top-k retrieved segments (or their parent
 * text, for parent-document strategy)?
 */
@Component
public class RecallEvaluator {

    private final EmbeddingModel embeddingModel;

    public RecallEvaluator(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public RecallResult evaluate(
            String strategyName,
            EmbeddingStore<TextSegment> store,
            List<GroundTruthQuery> queries,
            List<Integer> kValues) {

        Map<Integer, Double> recallAtK = new LinkedHashMap<>();
        boolean isParentDocumentStrategy = strategyName.equals("parent-document");

        int maxK = kValues.stream().max(Integer::compareTo).orElse(10);

        for (int k : kValues) {
            int hits = 0;

            for (GroundTruthQuery gt : queries) {
                Embedding queryEmbedding = embeddingModel.embed(gt.getQuery()).content();

                EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                        .queryEmbedding(queryEmbedding)
                        .maxResults(Math.max(k, maxK))
                        .build();

                EmbeddingSearchResult<TextSegment> result = store.search(request);
                List<EmbeddingMatch<TextSegment>> topK = result.matches().subList(
                        0, Math.min(k, result.matches().size()));

                boolean found = topK.stream().anyMatch(match ->
                        matchesGroundTruth(match, gt, isParentDocumentStrategy));

                if (found) {
                    hits++;
                }
            }

            double recall = queries.isEmpty() ? 0.0 : (double) hits / queries.size();
            recallAtK.put(k, recall);
        }

        return new RecallResult(strategyName, recallAtK);
    }

    private boolean matchesGroundTruth(
            EmbeddingMatch<TextSegment> match,
            GroundTruthQuery gt,
            boolean isParentDocumentStrategy) {

        TextSegment segment = match.embedded();

        String candidateText = isParentDocumentStrategy
                ? segment.metadata().getString(ParentDocumentChunker.PARENT_TEXT_KEY)
                : segment.text();

        if (candidateText == null) {
            candidateText = segment.text();
        }

        return normalize(candidateText).contains(normalize(gt.getExpectedSnippet()));
    }

    /**
     * PDF text extraction inserts a hard line break at every visual line wrap and
     * leaves inline citation markers (e.g. "[12]") in place, so raw extracted text
     * rarely matches a cleanly-written expected snippet verbatim. Collapse whitespace
     * and strip citation markers before comparing so matching reflects content, not
     * PDF layout artifacts.
     */
    private static String normalize(String text) {
        return text.replaceAll("\\[\\d+]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
