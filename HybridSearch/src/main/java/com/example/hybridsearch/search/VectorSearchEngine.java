package com.example.hybridsearch.search;

import com.example.hybridsearch.model.ScoredChunk;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;

import java.util.ArrayList;
import java.util.List;

public class VectorSearchEngine implements SearchEngine{

    private final EmbeddingStore<TextSegment> store;
    private final EmbeddingModel embeddingModel;

    public VectorSearchEngine(EmbeddingStore<TextSegment> store, EmbeddingModel embeddingModel) {
        this.store = store;
        this.embeddingModel = embeddingModel;
    }

    @Override
    public List<ScoredChunk> search(String query, int topK) throws Exception {
        Embedding queryEmbedding = embeddingModel.embed(query).content();

        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(topK)
                .build();

        EmbeddingSearchResult<TextSegment> result = store.search(request);

        List<ScoredChunk> scoredChunks = new ArrayList<>();
        int rank = 1;
        for(EmbeddingMatch<TextSegment> match: result.matches()){
            String chunkId = match.embedded().metadata().getString("chunkId");
            scoredChunks.add(new ScoredChunk(chunkId, match.embedded().text(), match.score(), rank++));
        }
        return scoredChunks;
    }

    @Override
    public String name() {
        return "vector-only";
    }
}
