package com.example.chunkbench.indexing;

import com.example.chunkbench.chunking.ChunkingStrategy;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class VectorStoreIndexer {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreIndexer.class);

    EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();

    /**
     * @param documents  the full document set (already loaded, one Document per source file)
     * @param strategies the chunking strategies to compare
     * @return a map of strategy name -> populated EmbeddingStore
     */
    public Map<String, EmbeddingStore<TextSegment>> buildIndexes(
            List<Document> documents,
            List<ChunkingStrategy> strategies) {

        Map<String, EmbeddingStore<TextSegment>> stores = new LinkedHashMap<>();

        for (ChunkingStrategy strategy : strategies) {
            log.info("Indexing with strategy: {}", strategy.name());

            EmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();

            // 1. Chunk every document in the set using this strategy
            List<TextSegment> allSegments = new ArrayList<>();
            for (Document doc : documents) {
                List<TextSegment> segments = strategy.chunk(doc);
                allSegments.addAll(segments);
            }
            log.info("  -> produced {} segments", allSegments.size());

            // 2. Embed in batches (avoid one giant call if the doc set is large)
            int batchSize = 100;
            for (int i = 0; i < allSegments.size(); i += batchSize) {
                List<TextSegment> batch = allSegments.subList(
                        i, Math.min(i + batchSize, allSegments.size()));

                Response<List<Embedding>> response = embeddingModel.embedAll(batch);
                List<Embedding> embeddings = response.content();

                // 3. Add embeddings + their source segments to this strategy's store
                store.addAll(embeddings, batch);
            }

            stores.put(strategy.name(), store);
            log.info("  -> indexing complete for '{}'", strategy.name());
        }

        return stores;
    }
}
