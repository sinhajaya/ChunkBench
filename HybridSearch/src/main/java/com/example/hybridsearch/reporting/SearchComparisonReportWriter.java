package com.example.hybridsearch.reporting;

import com.example.hybridsearch.evaluation.ComparisonEvaluator.QueryOutcome;
import org.springframework.stereotype.Component;

import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
public class SearchComparisonReportWriter {

    public void printAndWrite(List<QueryOutcome> outcomes, String outputPath) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# Hybrid Search vs. Vector-Only — Side-by-Side Comparison\n\n");
        sb.append("| Query | vector-only rank | keyword-bm25 rank | hybrid-rrf rank | Hybrid wins? |\n");
        sb.append("|---|---|---|---|---|\n");

        int hybridWinCount = 0;

        for (QueryOutcome outcome : outcomes) {
            Map<String, Integer> ranks = outcome.rankFoundByEngine;
            int vectorRank = ranks.getOrDefault("vector-only", -1);
            int keywordRank = ranks.getOrDefault("keyword-bm25", -1);
            int hybridRank = ranks.getOrDefault("hybrid-rrf", -1);

            boolean hybridWins = isBetter(hybridRank, vectorRank);
            if (hybridWins) hybridWinCount++;

            sb.append(String.format("| %s | %s | %s | %s | %s |\n",
                    truncate(outcome.queryText),
                    formatRank(vectorRank),
                    formatRank(keywordRank),
                    formatRank(hybridRank),
                    hybridWins ? "✅ YES" : "—"));
        }

        sb.append(String.format("\n**Hybrid outperformed vector-only on %d / %d queries.**\n",
                hybridWinCount, outcomes.size()));

        System.out.println(sb);

        try (FileWriter writer = new FileWriter(outputPath)) {
            writer.write(sb.toString());
        }
    }

    // "Better" = found at a lower rank number, or found by hybrid but missed entirely by vector-only
    private boolean isBetter(int hybridRank, int vectorRank) {
        if (hybridRank == -1) return false;
        if (vectorRank == -1) return true;
        return hybridRank < vectorRank;
    }

    private String formatRank(int rank) {
        return rank == -1 ? "not found" : "#" + rank;
    }

    private String truncate(String text) {
        return text.length() > 50 ? text.substring(0, 47) + "..." : text;
    }
}