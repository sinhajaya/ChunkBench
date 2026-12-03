package com.example.rerank;

import com.example.rerank.eval.RerankEvaluator;
import com.example.rerank.eval.TextMatch;
import com.example.rerank.expand.HydeExpander;
import com.example.rerank.expand.MultiQueryExpander;
import com.example.rerank.expand.NoExpansion;
import com.example.rerank.pipeline.ExtractiveAnswerer;
import com.example.rerank.pipeline.RagPipeline;
import com.example.rerank.rerank.CrossEncoderReranker;
import com.example.rerank.rerank.NoReranker;
import com.example.rerank.search.RankFusion;
import com.example.rerank.search.ScoredChunk;
import com.example.rerank.search.SearchEngine;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.scoring.ScoringModel;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class RerankSearchTests {

    private static ScoredChunk chunk(String id, String text, int rank) {
        return new ScoredChunk(id, text, "doc.pdf", 0, rank);
    }

    private static List<String> ids(List<ScoredChunk> chunks) {
        return chunks.stream().map(ScoredChunk::chunkId).toList();
    }

    // ---- RRF
    @Test
    void rrfRewardsChunksThatAppearInSeveralRankings() {
        var a = List.of(chunk("x", "", 1), chunk("y", "", 2));
        var b = List.of(chunk("z", "", 1), chunk("y", "", 2));
        // y: 1/62 + 1/62 beats x or z which only have 1/61.
        assertEquals(List.of("y", "x", "z"), ids(RankFusion.fuse(List.of(a, b), 10)));
    }

    @Test
    void rrfReassignsRanksAndHonoursTopK() {
        var fused = RankFusion.fuse(List.of(List.of(chunk("a", "", 1), chunk("b", "", 2), chunk("c", "", 3))), 2);
        assertEquals(2, fused.size());
        assertEquals(1, fused.get(0).rank());
        assertEquals(2, fused.get(1).rank());
    }

    // ---- expansion
    @Test
    void multiQueryParsingStripsNumberingBulletsAndDuplicates() {
        String reply = "1. why is oxygen released\n- what makes plants emit O2\n\n2) why is oxygen released\n";
        List<String> q = MultiQueryExpander.parse("original?", reply, 3);
        assertEquals(List.of("original?", "why is oxygen released", "what makes plants emit O2"), q);
    }

    @Test
    void multiQueryKeepsOriginalFirstAndCapsVariants() {
        List<String> q = new MultiQueryExpander(p -> "a\nb\nc\nd\ne", 2).expand("orig");
        assertEquals(List.of("orig", "a", "b"), q);
    }

    @Test
    void hydeReturnsOriginalPlusPassageAndFallsBackOnEmptyReply() {
        assertEquals(List.of("q", "A passage."), new HydeExpander(p -> " A passage. ").expand("q"));
        assertEquals(List.of("q"), new HydeExpander(p -> "  ").expand("q"));
    }

    // ---- re-ranking
    /** Scores each chunk by how many characters it has: a stand-in model with a predictable ordering. */
    private static final ScoringModel LENGTH_MODEL = new ScoringModel() {
        @Override
        public Response<List<Double>> scoreAll(List<TextSegment> segments, String query) {
            return Response.from(segments.stream().map(s -> (double) s.text().length()).toList());
        }
    };

    @Test
    void crossEncoderRerankerSortsByModelScoreAndRenumbers() {
        var candidates = List.of(chunk("short", "aa", 1), chunk("long", "aaaaaa", 2), chunk("mid", "aaaa", 3));
        var out = new CrossEncoderReranker(LENGTH_MODEL).rerank("q", candidates, 2);
        assertEquals(List.of("long", "mid"), ids(out));
        assertEquals(1, out.get(0).rank());
        assertEquals(2, out.get(1).rank());
        assertEquals(6.0, out.get(0).score());
    }

    @Test
    void realCrossEncoderPutsTheRelevantPassageFirst() {
        Path model = Path.of("models/model.onnx"), tok = Path.of("models/tokenizer.json");
        assumeTrue(Files.exists(model) && Files.exists(tok), "run scripts/download-reranker.sh to enable");
        var reranker = CrossEncoderReranker.fromFiles(model.toString(), tok.toString());
        var candidates = List.of(
                chunk("noise", "The French Revolution began in 1789 and reshaped European politics.", 1),
                chunk("answer", "Plants release oxygen because photosynthesis splits water molecules.", 2));
        var out = reranker.rerank("Why do plants release oxygen?", candidates, 2);
        assertEquals("answer", out.get(0).chunkId());
        assertTrue(out.get(0).score() > out.get(1).score());
    }

    // ---- pipeline wiring
    @Test
    void pipelineSearchesEveryExpandedQueryAndRerankersSeeTheOriginalQuestion() throws Exception {
        List<String> searched = new ArrayList<>();
        SearchEngine engine = new SearchEngine() {
            public List<ScoredChunk> search(String q, int k) {
                searched.add(q);
                return List.of(chunk("c-" + q, "text " + q, 1));
            }
            public String name() { return "fake"; }
        };
        String[] seenByReranker = new String[1];
        var spy = new com.example.rerank.rerank.Reranker() {
            public List<ScoredChunk> rerank(String q, List<ScoredChunk> c, int k) { seenByReranker[0] = q; return c; }
            public String name() { return "spy"; }
        };
        var pipeline = new RagPipeline("t", engine, new MultiQueryExpander(p -> "alt one\nalt two", 2), spy, 5);

        var result = pipeline.retrieve("orig", 5);

        assertEquals(List.of("orig", "alt one", "alt two"), searched);
        assertEquals(3, result.size());           // three distinct chunks fused
        assertEquals("orig", seenByReranker[0]);  // NOT a HyDE/multi-query rewrite
    }

    @Test
    void noExpansionAndNoRerankerAreTransparent() throws Exception {
        SearchEngine engine = new SearchEngine() {
            public List<ScoredChunk> search(String q, int k) { return List.of(chunk("a", "", 1), chunk("b", "", 2)); }
            public String name() { return "fake"; }
        };
        var out = new RagPipeline("t", engine, new NoExpansion(), new NoReranker(), 5).retrieve("q", 1);
        assertEquals(List.of("a"), ids(out));
    }

    // ---- evaluation helpers
    @Test
    void textMatchIgnoresLineWrapsHyphenationAndCitations() {
        assertTrue(TextMatch.contains("light-\nindependent reactions [12] occur", "light-independent reactions occur"));
        assertFalse(TextMatch.contains("something else", "light-independent"));
    }

    @Test
    void rankOfReturnsPositionOfFirstMatchOrMinusOne() {
        var results = List.of(chunk("a", "nothing", 1), chunk("b", "the answer sentence", 2));
        assertEquals(2, RerankEvaluator.rankOf(results, "answer sentence"));
        assertEquals(-1, RerankEvaluator.rankOf(results, "missing"));
    }

    @Test
    void extractiveAnswererReturnsFirstSentence() {
        var a = new ExtractiveAnswerer().answer("q", List.of(chunk("a", "First sentence. Second one.", 1)));
        assertEquals("First sentence.", a);
    }
}
