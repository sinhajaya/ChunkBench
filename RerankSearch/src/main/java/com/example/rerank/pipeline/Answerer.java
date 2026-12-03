package com.example.rerank.pipeline;

import com.example.rerank.search.ScoredChunk;

import java.util.List;

public interface Answerer {
    String answer(String question, List<ScoredChunk> contexts);
}
