package com.example.chunkbench.reporting;

import com.example.chunkbench.evaluation.RecallResult;
import org.springframework.stereotype.Component;

import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Prints the recall comparison table to console and writes it to a markdown file.
 */
@Component
public class ComparisonReportWriter {

    public void printToConsole(List<RecallResult> results, List<Integer> kValues) {
        System.out.println(buildTable(results, kValues));
    }

    public void writeMarkdown(List<RecallResult> results, List<Integer> kValues, String outputPath)
            throws IOException {
        try (FileWriter writer = new FileWriter(outputPath)) {
            writer.write("# ChunkBench — Retrieval Recall Comparison\n\n");
            writer.write(buildTable(results, kValues));
        }
    }

    private String buildTable(List<RecallResult> results, List<Integer> kValues) {
        StringBuilder sb = new StringBuilder();

        sb.append(String.format("%-22s", "Strategy"));
        for (int k : kValues) {
            sb.append(String.format("| Recall@%-5d", k));
        }
        sb.append("\n");

        sb.append("-".repeat(22));
        for (int k : kValues) {
            sb.append("|").append("-".repeat(13));
        }
        sb.append("\n");

        for (RecallResult result : results) {
            sb.append(String.format("%-22s", result.getStrategyName()));
            for (int k : kValues) {
                double recall = result.getRecallAtK().getOrDefault(k, 0.0);
                sb.append(String.format("| %-12s", String.format("%.2f", recall)));
            }
            sb.append("\n");
        }

        return sb.toString();
    }
}
