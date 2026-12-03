package com.example.rerank.search;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;

import java.util.ArrayList;
import java.util.List;

public class VectorSearchEngine implements SearchEngine {
    private final EmbeddingStore<TextSegment> store;
    private final EmbeddingModel model;

    public VectorSearchEngine(EmbeddingStore<TextSegment> store, EmbeddingModel model) {
        this.store = store;
        this.model = model;
    }

    @Override
    public List<ScoredChunk> search(String query, int topK) {
        var request = EmbeddingSearchRequest.builder()
                .queryEmbedding(model.embed(query).content())
                .maxResults(topK)
                .build();
        List<ScoredChunk> out = new ArrayList<>();
        int rank = 1;
        for (EmbeddingMatch<TextSegment> m : store.search(request).matches()) {
            TextSegment s = m.embedded();
            out.add(new ScoredChunk(s.metadata().getString("chunkId"), s.text(),
                    s.metadata().getString("fileName"), m.score(), rank++));
        }
        return out;
    }

    @Override
    public String name() { return "vector"; }
}
