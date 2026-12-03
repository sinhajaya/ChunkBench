package com.example.rerank.expand;

import java.util.List;

/**
 * Turns one user question into one or more search queries. The ORIGINAL question must always be
 * first, so expansion can only add recall, never replace what the user actually asked.
 */
public interface QueryExpander {
    List<String> expand(String question);

    String name();
}
