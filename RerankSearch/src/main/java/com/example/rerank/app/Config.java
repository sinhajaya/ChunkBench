package com.example.rerank.app;

/** File locations (relative to the RerankSearch directory). Override any with -Dname=value. */
public final class Config {
    private Config() {}

    public static final String DOCS_DIR = get("docs", "../src/main/resources/docs");
    public static final String GROUND_TRUTH = get("groundTruth", "../src/main/resources/ground_truth.json");
    public static final String TESTSET = get("testset", "../RagasEval/eval/testset.json");
    public static final String EXPORT_OUT = get("exportOut", "../RagasEval/results/answers.json");
    public static final String REPORT_OUT = get("reportOut", "results/rerank_comparison.md");
    public static final String RERANK_MODEL = get("rerankModel", "models/model.onnx");
    public static final String RERANK_TOKENIZER = get("rerankTokenizer", "models/tokenizer.json");

    /** How many candidates each engine contributes, and how many survive fusion into the re-ranking pool. */
    public static final int POOL = 20;

    private static String get(String key, String fallback) {
        return System.getProperty(key, fallback);
    }
}
