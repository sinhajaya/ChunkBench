package com.example.hybridsearch.evaluation;

import com.example.hybridsearch.model.ScoredChunk;
import com.example.hybridsearch.search.SearchEngine;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the same query set against multiple engines and records, per query,
 * whether each engine's top-k results contain the expected snippet, plus
 * the actual rank at which the correct chunk appeared (rank -1 = not found).
 */
@Component
public class ComparisonEvaluator {

    public static class QueryOutcome {
        public final String queryId;
        public final String queryText;
        public final Map<String, Integer> rankFoundByEngine; // engine name -> rank (-1 if not found)

        public QueryOutcome(String queryId, String queryText, Map<String, Integer> rankFoundByEngine) {
            this.queryId = queryId;
            this.queryText = queryText;
            this.rankFoundByEngine = rankFoundByEngine;
        }
    }

    public List<QueryOutcome> evaluate(
            List<TestQuery> testQueries,
            List<SearchEngine> engines,
            int topK) throws Exception {

        List<QueryOutcome> outcomes = new java.util.ArrayList<>();

        for (TestQuery tq : testQueries) {
            Map<String, Integer> rankByEngine = new LinkedHashMap<>();

            String normalizedExpected = normalize(tq.getExpectedSnippet());

            for (SearchEngine engine : engines) {
                List<ScoredChunk> results = engine.search(tq.getQuery(), topK);
                int foundAtRank = -1;
                for (ScoredChunk chunk : results) {
                    if (normalize(chunk.getText()).contains(normalizedExpected)) {
                        foundAtRank = chunk.getRank();
                        break;
                    }
                }
                rankByEngine.put(engine.name(), foundAtRank);
            }

            outcomes.add(new QueryOutcome(tq.getId(), tq.getQuery(), rankByEngine));
        }

        return outcomes;
    }

    /**
     * PDF text extraction inserts a hard line break at every visual line wrap,
     * splits hyphenated words across that break (e.g. "light-\nindependent"),
     * and leaves inline citation/footnote markers in place (numeric "[12]" or
     * lettered "[m]"). Collapse whitespace, rejoin hyphenated line-wraps, and
     * strip citation markers before comparing so matching reflects content,
     * not PDF layout artifacts.
     */
    private static String normalize(String text) {
        return text.replaceAll("\\[[A-Za-z0-9]+]", "")
                .replaceAll("\\s+", " ")
                .replaceAll("-\\s", "-")
                .trim();
    }
}