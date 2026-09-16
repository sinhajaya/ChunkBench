package com.example.hybridsearch.search;

import com.example.hybridsearch.model.ScoredChunk;

import java.util.List;

public interface SearchEngine {

    List<ScoredChunk> search(String query, int topK) throws Exception;

    String name();
}