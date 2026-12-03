package com.example.rerank.eval;

import com.example.rerank.eval.RerankEvaluator.Outcome;
import com.example.rerank.eval.RerankEvaluator.Summary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Renders the before/after comparison as markdown (also echoed to the console). */
public final class ComparisonReport {
    private static final int SHOWCASE = 5;

    private ComparisonReport() {}

    public static String render(List<Outcome> outcomes, List<String> pipelines, String baseline, String improved, int depth) {
        StringBuilder sb = new StringBuilder("# M3: Query Expansion & Re-Ranking\n\n");
        sb.append("Queries: ").append(outcomes.size()).append(". A query counts as a hit when the retrieved chunk contains the "
                + "expected source sentence. Rank `-` = not in the top ").append(depth).append(".\n\n");

        sb.append("## Summary (all queries)\n\n| Pipeline | Top-1 | Top-3 | Found in top ").append(depth).append(" | MRR |\n|---|---|---|---|---|\n");
        for (String p : pipelines) {
            Summary s = RerankEvaluator.summarize(p, outcomes);
            sb.append(String.format("| %s | %d/%d | %d/%d | %d/%d | %.3f |%n", p, s.hitAt1(), s.queries(),
                    s.hitAt3(), s.queries(), s.foundAtDepth(), s.queries(), s.mrr()));
        }

        // Showcase: chosen using ONLY the baseline ranks (before looking at the improved pipeline),
        // so it is not cherry-picked: the first queries where the answer was retrievable but not in the top 3.
        List<Outcome> showcase = new ArrayList<>();
        for (Outcome o : outcomes) {
            int r = o.rankByPipeline().get(baseline);
            if (r > 3 && showcase.size() < SHOWCASE) showcase.add(o);
        }
        sb.append("\n## Showcase: first ").append(SHOWCASE).append(" queries where `").append(baseline)
                .append("` had the answer outside the top 3\n\n| Query | ").append(baseline).append(" | ").append(improved).append(" | In top 3 now? |\n|---|---|---|---|\n");
        for (Outcome o : showcase) {
            int before = o.rankByPipeline().get(baseline), after = o.rankByPipeline().get(improved);
            sb.append(String.format("| %s | %s | %s | %s |%n", shorten(o.query().query()), fmt(before), fmt(after),
                    after != -1 && after <= 3 ? "yes" : "no"));
        }

        // Chosen AFTER seeing both result sets (post-hoc), so it is labelled as such: the net top-3 gain
        // is the honest headline; this section just names the queries behind it.
        sb.append("\n## Top-3 movement, `").append(baseline).append("` -> `").append(improved).append("` (post-hoc)\n\n");
        sb.append("Entered the top 3:\n\n");
        int entered = 0, left = 0;
        StringBuilder leftText = new StringBuilder();
        for (Outcome o : outcomes) {
            int before = o.rankByPipeline().get(baseline), after = o.rankByPipeline().get(improved);
            boolean wasIn = before != -1 && before <= 3, isIn = after != -1 && after <= 3;
            if (!wasIn && isIn) {
                entered++;
                sb.append(String.format("- %s: %s -> %s%n", shorten(o.query().query()), fmt(before), fmt(after)));
            } else if (wasIn && !isIn) {
                left++;
                leftText.append(String.format("- %s: %s -> %s%n", shorten(o.query().query()), fmt(before), fmt(after)));
            }
        }
        if (entered == 0) sb.append("None.\n");
        sb.append("\nLeft the top 3:\n\n").append(left == 0 ? "None.\n" : leftText.toString());
        sb.append(String.format("%nNet change in top-3 hits: %+d%n", entered - left));

        // Regressions are reported too: a re-ranker is not free of mistakes.
        sb.append("\n## Regressions (`").append(improved).append("` worse than `").append(baseline).append("`)\n\n");
        int regressions = 0;
        for (Outcome o : outcomes) {
            int before = o.rankByPipeline().get(baseline), after = o.rankByPipeline().get(improved);
            boolean worse = before != -1 && (after == -1 || after > before);
            if (worse) {
                regressions++;
                sb.append(String.format("- %s: %s -> %s%n", shorten(o.query().query()), fmt(before), fmt(after)));
            }
        }
        if (regressions == 0) sb.append("None.\n");

        sb.append("\n## All queries\n\n| Id | Query | ").append(String.join(" | ", pipelines)).append(" |\n|---|---|")
                .append("---|".repeat(pipelines.size())).append("\n");
        for (Outcome o : outcomes) {
            sb.append("| ").append(o.query().id()).append(" | ").append(shorten(o.query().query()));
            for (String p : pipelines) sb.append(" | ").append(fmt(o.rankByPipeline().get(p)));
            sb.append(" |\n");
        }
        return sb.toString();
    }

    public static void write(String markdown, Path out) throws IOException {
        Files.createDirectories(out.getParent());
        Files.writeString(out, markdown);
    }

    private static String fmt(int rank) { return rank == -1 ? "-" : "#" + rank; }

    private static String shorten(String s) { return s.length() <= 70 ? s : s.substring(0, 67) + "..."; }
}
