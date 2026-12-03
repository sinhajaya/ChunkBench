package com.example.rerank.app;

import com.example.rerank.eval.ComparisonReport;
import com.example.rerank.eval.GroundTruthQuery;
import com.example.rerank.eval.RerankEvaluator;
import com.example.rerank.expand.HydeExpander;
import com.example.rerank.expand.MultiQueryExpander;
import com.example.rerank.expand.NoExpansion;
import com.example.rerank.expand.QueryExpander;
import com.example.rerank.index.SearchIndex;
import com.example.rerank.llm.AnthropicLlm;
import com.example.rerank.llm.LlmClient;
import com.example.rerank.loading.DocumentLoader;
import com.example.rerank.pipeline.Answerer;
import com.example.rerank.pipeline.ExtractiveAnswerer;
import com.example.rerank.pipeline.LlmAnswerer;
import com.example.rerank.pipeline.RagPipeline;
import com.example.rerank.rerank.CrossEncoderReranker;
import com.example.rerank.rerank.NoReranker;
import com.example.rerank.rerank.Reranker;
import com.example.rerank.search.ScoredChunk;
import com.example.rerank.search.SearchEngine;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Commands:
 *   compare                         M3 demo: hybrid vs hybrid+rerank (+ expansion variants if ANTHROPIC_API_KEY is set)
 *   ask "question" [options]        run one question through a pipeline and print the retrieved chunks (and answer)
 *   export [options]                M4: run the 20-question RAGAS test set and write RagasEval/results/answers.json
 *
 * Options: --expand none|multi|hyde   --rerank on|off   --top-k N   --answerer llm|extractive
 */
public class Main {
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage: compare | ask \"question\" [options] | export [options]");
            return;
        }
        Map<String, String> opts = parseOptions(args);
        switch (args[0]) {
            case "compare" -> compare();
            case "ask" -> ask(args.length > 1 ? args[1] : "", opts);
            case "export" -> export(opts);
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    // ------------------------------------------------------------------ compare
    private static void compare() throws Exception {
        SearchIndex index = buildIndex();
        SearchEngine hybrid = index.hybrid(Config.POOL);
        Reranker cross = loadReranker();

        List<RagPipeline> pipelines = new ArrayList<>();
        pipelines.add(new RagPipeline("hybrid", hybrid, new NoExpansion(), new NoReranker(), Config.POOL));
        pipelines.add(new RagPipeline("hybrid+rerank", hybrid, new NoExpansion(), cross, Config.POOL));

        if (AnthropicLlm.isConfigured()) {
            LlmClient llm = AnthropicLlm.fromEnv();
            QueryExpander multi = new MultiQueryExpander(llm, 3);
            QueryExpander hyde = new HydeExpander(llm);
            pipelines.add(new RagPipeline("multi-query+hybrid", hybrid, multi, new NoReranker(), Config.POOL));
            pipelines.add(new RagPipeline("multi-query+hybrid+rerank", hybrid, multi, cross, Config.POOL));
            pipelines.add(new RagPipeline("hyde+hybrid", hybrid, hyde, new NoReranker(), Config.POOL));
            pipelines.add(new RagPipeline("hyde+hybrid+rerank", hybrid, hyde, cross, Config.POOL));
        } else {
            System.out.println("ANTHROPIC_API_KEY not set: skipping query-expansion pipelines (re-ranking comparison only).");
        }

        List<GroundTruthQuery> queries = JSON.readValue(new File(Config.GROUND_TRUTH), new TypeReference<>() {});
        List<RerankEvaluator.Outcome> outcomes = new RerankEvaluator(Config.POOL).evaluate(queries, pipelines);

        String report = ComparisonReport.render(outcomes, pipelines.stream().map(RagPipeline::name).toList(),
                "hybrid", "hybrid+rerank", Config.POOL);
        ComparisonReport.write(report, Path.of(Config.REPORT_OUT));
        System.out.println(report);
        System.out.println("Wrote " + Config.REPORT_OUT);
    }

    // ------------------------------------------------------------------ ask
    private static void ask(String question, Map<String, String> opts) throws Exception {
        if (question.isBlank() || question.startsWith("--")) {
            throw new IllegalArgumentException("Usage: ask \"your question\" [--expand none|multi|hyde] [--rerank on|off]");
        }
        SearchIndex index = buildIndex();
        RagPipeline pipeline = buildPipeline(index, opts);
        List<ScoredChunk> contexts = pipeline.retrieve(question, Integer.parseInt(opts.getOrDefault("top-k", "4")));

        System.out.println("\nPipeline: " + pipeline.name() + "\nQuestion: " + question + "\n");
        for (ScoredChunk c : contexts) {
            System.out.printf("#%d [%s] score=%.3f%n%s%n%n", c.rank(), c.source(), c.score(), c.text().replaceAll("\\s+", " "));
        }
        Answerer answerer = chooseAnswerer(opts);
        System.out.println("Answer (" + answerer.getClass().getSimpleName() + "): " + answerer.answer(question, contexts));
    }

    // ------------------------------------------------------------------ export (M4)
    private static void export(Map<String, String> opts) throws Exception {
        SearchIndex index = buildIndex();
        RagPipeline pipeline = buildPipeline(index, opts);
        Answerer answerer = chooseAnswerer(opts);
        int topK = Integer.parseInt(opts.getOrDefault("top-k", "4"));

        List<Map<String, Object>> testset = JSON.readValue(new File(Config.TESTSET), new TypeReference<>() {});
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> item : testset) {
            String question = (String) item.get("question");
            List<ScoredChunk> contexts = pipeline.retrieve(question, topK);

            // Field names are the contract with RagasEval/eval/run_eval.py.
            Map<String, Object> row = new LinkedHashMap<>(item);
            row.put("pipeline", pipeline.name());
            row.put("contexts", contexts.stream().map(ScoredChunk::text).toList());
            row.put("context_ids", contexts.stream().map(ScoredChunk::chunkId).toList());
            row.put("answer", answerer.answer(question, contexts));
            rows.add(row);
            System.out.printf("%s -> %s%n", item.get("id"), row.get("answer").toString().replaceAll("\\s+", " "));
        }
        Path out = Path.of(Config.EXPORT_OUT);
        Files.createDirectories(out.getParent());
        JSON.writeValue(out.toFile(), rows);
        System.out.printf("Wrote %d rows to %s (pipeline=%s, answerer=%s)%n", rows.size(), out, pipeline.name(),
                answerer.getClass().getSimpleName());
    }

    // ------------------------------------------------------------------ wiring helpers
    private static SearchIndex buildIndex() throws Exception {
        SearchIndex index = SearchIndex.build(DocumentLoader.loadAllPdfs(Config.DOCS_DIR));
        System.out.println("Indexed " + index.chunkCount() + " chunks");
        return index;
    }

    private static Reranker loadReranker() {
        if (!Files.exists(Path.of(Config.RERANK_MODEL)) || !Files.exists(Path.of(Config.RERANK_TOKENIZER))) {
            throw new IllegalStateException("Cross-encoder model missing. Run ./scripts/download-reranker.sh first.");
        }
        return CrossEncoderReranker.fromFiles(Config.RERANK_MODEL, Config.RERANK_TOKENIZER);
    }

    private static RagPipeline buildPipeline(SearchIndex index, Map<String, String> opts) {
        String expand = opts.getOrDefault("expand", "none");
        boolean rerank = !opts.getOrDefault("rerank", "on").equals("off");

        QueryExpander expander = switch (expand) {
            case "none" -> new NoExpansion();
            case "multi" -> new MultiQueryExpander(AnthropicLlm.fromEnv(), 3);
            case "hyde" -> new HydeExpander(AnthropicLlm.fromEnv());
            default -> throw new IllegalArgumentException("--expand must be none|multi|hyde");
        };
        String name = ("none".equals(expand) ? "" : expand + "+") + "hybrid" + (rerank ? "+rerank" : "");
        return new RagPipeline(name, index.hybrid(Config.POOL), expander,
                rerank ? loadReranker() : new NoReranker(), Config.POOL);
    }

    private static Answerer chooseAnswerer(Map<String, String> opts) {
        String which = opts.getOrDefault("answerer", AnthropicLlm.isConfigured() ? "llm" : "extractive");
        if (which.equals("llm")) return new LlmAnswerer(AnthropicLlm.fromEnv());
        System.out.println("WARNING: using the offline ExtractiveAnswerer. Answers are NOT LLM-generated.");
        return new ExtractiveAnswerer();
    }

    /** Parses "--key value" pairs; positional arguments (command, question) are ignored here. */
    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> opts = new LinkedHashMap<>();
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].startsWith("--")) opts.put(args[i].substring(2), args[i + 1]);
        }
        return opts;
    }
}
