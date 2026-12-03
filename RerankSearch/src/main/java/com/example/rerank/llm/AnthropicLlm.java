package com.example.rerank.llm;

import dev.langchain4j.model.anthropic.AnthropicChatModel;

/** Claude via LangChain4j. Reads ANTHROPIC_API_KEY; model overridable with RAG_MODEL. */
public final class AnthropicLlm implements LlmClient {
    private final AnthropicChatModel model;

    private AnthropicLlm(AnthropicChatModel model) { this.model = model; }

    public static boolean isConfigured() {
        String key = System.getenv("ANTHROPIC_API_KEY");
        return key != null && !key.isBlank();
    }

    public static AnthropicLlm fromEnv() {
        if (!isConfigured()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY is not set");
        }
        String modelName = System.getenv().getOrDefault("RAG_MODEL", "claude-sonnet-5-5");
        return new AnthropicLlm(AnthropicChatModel.builder()
                .apiKey(System.getenv("ANTHROPIC_API_KEY"))
                .modelName(modelName)
                .temperature(0.0)   // deterministic-ish: same question -> same expansion/answer
                .maxTokens(400)
                .build());
    }

    @Override
    public String complete(String prompt) {
        return model.generate(prompt);
    }
}
