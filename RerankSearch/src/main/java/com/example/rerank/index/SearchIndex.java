package com.example.rerank.index;

import com.example.rerank.search.HybridSearchEngine;
import com.example.rerank.search.KeywordSearchEngine;
import com.example.rerank.search.SearchEngine;
import com.example.rerank.search.VectorSearchEngine;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Chunks the documents ONCE (recursive 500/50, the M1 winner) and builds both a vector index and a
 * BM25 index over those identical chunks, so every engine retrieves from the same units.
 */
public final class SearchIndex {
    private static final int CHUNK_SIZE = 500;
    private static final int CHUNK_OVERLAP = 50;

    private final List<TextSegment> chunks;
    private final SearchEngine vector;
    private final SearchEngine keyword;

    private SearchIndex(List<TextSegment> chunks, SearchEngine vector, SearchEngine keyword) {
        this.chunks = chunks;
        this.vector = vector;
        this.keyword = keyword;
    }

    public static SearchIndex build(List<Document> documents) throws IOException {
        EmbeddingModel model = new AllMiniLmL6V2EmbeddingModel();
        List<TextSegment> chunks = new ArrayList<>();
        int counter = 0;
        for (Document doc : documents) {
            for (TextSegment seg : DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP).split(doc)) {
                seg.metadata().put("chunkId", "chunk-" + counter++);
                chunks.add(seg);
            }
        }

        InMemoryEmbeddingStore<TextSegment> vectorStore = new InMemoryEmbeddingStore<>();
        for (int i = 0; i < chunks.size(); i += 100) {
            List<TextSegment> batch = chunks.subList(i, Math.min(i + 100, chunks.size()));
            List<Embedding> embeddings = model.embedAll(batch).content();
            vectorStore.addAll(embeddings, batch);
        }

        Directory lucene = new ByteBuffersDirectory();
        IndexWriterConfig cfg = new IndexWriterConfig(new StandardAnalyzer());
        cfg.setSimilarity(new BM25Similarity());
        try (IndexWriter writer = new IndexWriter(lucene, cfg)) {
            for (TextSegment seg : chunks) {
                var d = new org.apache.lucene.document.Document();
                d.add(new StringField("chunkId", seg.metadata().getString("chunkId"), Field.Store.YES));
                d.add(new StringField("fileName", seg.metadata().getString("fileName"), Field.Store.YES));
                d.add(new TextField("content", seg.text(), Field.Store.YES));
                writer.addDocument(d);
            }
        }
        return new SearchIndex(chunks, new VectorSearchEngine(vectorStore, model), new KeywordSearchEngine(lucene));
    }

    public int chunkCount() { return chunks.size(); }

    public SearchEngine vector() { return vector; }

    public SearchEngine keyword() { return keyword; }

    /** @param poolPerEngine how many candidates each engine contributes before RRF fusion */
    public SearchEngine hybrid(int poolPerEngine) { return new HybridSearchEngine(vector, keyword, poolPerEngine); }
}
