package com.example.rerank.llm;

/** Minimal "prompt in, text out" abstraction so expanders/answerers can be unit-tested with a fake. */
@FunctionalInterface
public interface LlmClient {
    String complete(String prompt);
}
