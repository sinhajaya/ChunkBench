package com.example.rerank.expand;

import java.util.List;

public class NoExpansion implements QueryExpander {
    @Override
    public List<String> expand(String question) { return List.of(question); }

    @Override
    public String name() { return "none"; }
}
