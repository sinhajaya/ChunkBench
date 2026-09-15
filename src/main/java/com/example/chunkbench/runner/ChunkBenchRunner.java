package com.example.chunkbench.runner;

import com.example.chunkbench.chunking.ChunkingStrategy;
import com.example.chunkbench.chunking.FixedSizeChunker;
import com.example.chunkbench.chunking.ParentDocumentChunker;
import com.example.chunkbench.chunking.RecursiveChunker;
import com.example.chunkbench.evaluation.GroundTruthQuery;
import com.example.chunkbench.evaluation.RecallEvaluator;
import com.example.chunkbench.evaluation.RecallResult;
import com.example.chunkbench.indexing.VectorStoreIndexer;
import com.example.chunkbench.loading.DocumentLoader;
import com.example.chunkbench.reporting.ComparisonReportWriter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ChunkBenchRunner implements CommandLineRunner {

    private static final String DOCS_DIR = "src/main/resources/docs";
    private static final String GROUND_TRUTH_PATH = "src/main/resources/ground_truth.json";
    private static final String REPORT_OUTPUT_PATH = "results/comparison.md";
    private static final List<Integer> K_VALUES = List.of(1, 3, 5, 10);

    private final VectorStoreIndexer indexer;
    private final RecallEvaluator evaluator;
    private final ComparisonReportWriter reportWriter;

    public ChunkBenchRunner(
            VectorStoreIndexer indexer,
            RecallEvaluator evaluator,
            ComparisonReportWriter reportWriter) {
        this.indexer = indexer;
        this.evaluator = evaluator;
        this.reportWriter = reportWriter;
    }

    @Override
    public void run(String... args) throws Exception {
        // 1. Load source documents
        List<Document> documents = DocumentLoader.loadAllPdfs(DOCS_DIR);

        // 2. Load ground truth
        ObjectMapper mapper = new ObjectMapper();
        List<GroundTruthQuery> groundTruth = mapper.readValue(
                new File(GROUND_TRUTH_PATH),
                new TypeReference<List<GroundTruthQuery>>() {});

        // 3. Define the strategies under comparison
        List<ChunkingStrategy> strategies = List.of(
                new FixedSizeChunker(500, 50),
                new RecursiveChunker(500, 50),
                new ParentDocumentChunker(2000, 300, 30)
        );

        // 4. Index each strategy into its own vector store
        Map<String, EmbeddingStore<TextSegment>> stores =
                indexer.buildIndexes(documents, strategies);

        // 5. Evaluate recall@k for each strategy
        List<RecallResult> results = new ArrayList<>();
        for (ChunkingStrategy strategy : strategies) {
            EmbeddingStore<TextSegment> store = stores.get(strategy.name());
            RecallResult result = evaluator.evaluate(strategy.name(), store, groundTruth, K_VALUES);
            results.add(result);
        }

        // 6. Report
        new File("results").mkdirs();
        reportWriter.printToConsole(results, K_VALUES);
        reportWriter.writeMarkdown(results, K_VALUES, REPORT_OUTPUT_PATH);

        System.out.println("\nReport written to " + REPORT_OUTPUT_PATH);
    }
}
