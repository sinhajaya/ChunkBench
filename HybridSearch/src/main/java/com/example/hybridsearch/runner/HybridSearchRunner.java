package com.example.hybridsearch.runner;

import com.example.hybridsearch.evaluation.ComparisonEvaluator;
import com.example.hybridsearch.evaluation.TestQuery;
import com.example.hybridsearch.indexing.KeywordIndexer;
import com.example.hybridsearch.indexing.VectorIndexer;
import com.example.hybridsearch.loading.DocumentLoader;
import com.example.hybridsearch.reporting.SearchComparisonReportWriter;
import com.example.hybridsearch.search.HybridSearchEngine;
import com.example.hybridsearch.search.KeywordSearchEngine;
import com.example.hybridsearch.search.SearchEngine;
import com.example.hybridsearch.search.VectorSearchEngine;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.model.embedding.EmbeddingModel;
import org.apache.lucene.store.Directory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

@Component
public class HybridSearchRunner implements CommandLineRunner {

    private static final String DOCS_DIR = "src/main/resources/docs";
    private static final String QUERIES_PATH = "src/main/resources/test_queries.json";
    private static final String REPORT_PATH = "results/hybrid_comparison.md";
    private static final int TOP_K = 30;
    private static final int CANDIDATE_POOL_SIZE = 15; // per-engine pool before RRF fusion

    private final EmbeddingModel embeddingModel;
    private final VectorIndexer vectorIndexer;
    private final KeywordIndexer keywordIndexer;
    private final ComparisonEvaluator evaluator;
    private final SearchComparisonReportWriter reportWriter;

    public HybridSearchRunner(
            EmbeddingModel embeddingModel,
            VectorIndexer vectorIndexer,
            KeywordIndexer keywordIndexer,
            ComparisonEvaluator evaluator,
            SearchComparisonReportWriter reportWriter) {
        this.embeddingModel = embeddingModel;
        this.vectorIndexer = vectorIndexer;
        this.keywordIndexer = keywordIndexer;
        this.evaluator = evaluator;
        this.reportWriter = reportWriter;
    }

    @Override
    public void run(String... args) throws Exception {
        // 1. Load documents
        List<Document> documents = DocumentLoader.loadAllPdfs(DOCS_DIR);

        // 2. Build vector index (also produces the canonical chunk list)
        VectorIndexer.IndexResult vectorIndexResult = vectorIndexer.buildIndex(documents);

        // 3. Build keyword index over the SAME chunks
        Directory luceneIndex = keywordIndexer.buildIndex(vectorIndexResult.chunks);

        // 4. Wire up the three engines under comparison
        SearchEngine vectorEngine = new VectorSearchEngine(vectorIndexResult.vectorStore, embeddingModel);
        SearchEngine keywordEngine = new KeywordSearchEngine(luceneIndex);
        SearchEngine hybridEngine = new HybridSearchEngine(vectorEngine, keywordEngine, CANDIDATE_POOL_SIZE);

        List<SearchEngine> engines = List.of(vectorEngine, keywordEngine, hybridEngine);

        // 5. Load test queries
        ObjectMapper mapper = new ObjectMapper();
        List<TestQuery> testQueries = mapper.readValue(
                new File(QUERIES_PATH), new TypeReference<List<TestQuery>>() {});

        // 6. Evaluate all engines on all queries
        List<ComparisonEvaluator.QueryOutcome> outcomes = evaluator.evaluate(testQueries, engines, TOP_K);

        // 7. Report
        new File("results").mkdirs();
        reportWriter.printAndWrite(outcomes, REPORT_PATH);
    }
}