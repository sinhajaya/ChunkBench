# ChunkBench

Two small, independent Spring Boot benchmarks for RAG retrieval, sharing the
same three sample PDFs:

- **[ChunkBench](#chunkbench-1)** (this root project) — compares document
  **chunking strategies** by measuring recall@k.
- **[HybridSearch](#hybridsearch)** (`HybridSearch/`) — compares **vector,
  keyword (BM25), and hybrid (RRF) search** on a single fixed chunking
  strategy.

## ChunkBench

A small Spring Boot benchmark that compares document **chunking strategies** for
Retrieval-Augmented Generation (RAG) by measuring **recall@k** against a fixed
ground-truth query set.

It answers one question: *for this corpus, which way of splitting documents
into chunks makes it most likely that a semantic search actually retrieves the
passage containing the answer?*

## How it works

On startup (`ChunkBenchRunner`), the pipeline runs end to end:

1. **Load** — every PDF in `src/main/resources/docs/` is parsed with Apache
   PDFBox (`DocumentLoader`) into a LangChain4j `Document`.
2. **Chunk** — each document is split by every strategy under comparison
   (`ChunkingStrategy` implementations).
3. **Index** — each strategy's chunks are embedded (`AllMiniLmL6V2EmbeddingModel`,
   a local ONNX model — no API key required) and stored in an in-memory vector
   store, one store per strategy (`VectorStoreIndexer`).
4. **Evaluate** — for every query in `ground_truth.json`, each strategy's store
   is searched and recall@k is computed: did the expected snippet text appear
   in the top-k retrieved chunks? (`RecallEvaluator`)
5. **Report** — results are printed to the console and written to
   `results/comparison.md` (`ComparisonReportWriter`).

## Chunking strategies

| Strategy | Class | Approach |
|---|---|---|
| `fixed-size` | `FixedSizeChunker` | Naive sliding window: fixed character length + overlap, no awareness of sentence/paragraph boundaries. The deliberate baseline. |
| `recursive-semantic` | `RecursiveChunker` | Splits on paragraph → sentence → word boundaries, only hard-cutting when a unit still exceeds the max size. What most production RAG pipelines default to. |
| `parent-document` | `ParentDocumentChunker` | Splits into large "parent" chunks first, then splits each parent into small "child" chunks used for embedding/search. Each child carries its parent's full text in metadata, so retrieval returns the wider context instead of a narrow fragment. |

Strategies and their parameters are configured in `ChunkBenchRunner`:

```java
List<ChunkingStrategy> strategies = List.of(
        new FixedSizeChunker(500, 50),
        new RecursiveChunker(500, 50),
        new ParentDocumentChunker(2000, 300, 30)
);
```

## Recall matching

`RecallEvaluator` counts a query as a "hit" at k if the expected snippet text
appears inside any of the top-k retrieved chunks (or, for `parent-document`,
inside the retrieved chunk's *parent* text via the `parentText` metadata key).

Matching normalizes both sides first (collapses PDF-extraction line breaks and
whitespace to single spaces, strips inline citation markers like `[12]`) before
doing a substring check — this avoids false negatives caused by PDF text
extraction artifacts rather than real retrieval misses.

## Ground truth

`src/main/resources/ground_truth.json` holds the query set: 38 questions across
the three sample documents (`Photosynthesis.pdf`, `History_of_the_Internet.pdf`,
`Artificial_intelligence.pdf`), each with the exact expected answer snippet.

```json
{
  "id": "photo-01",
  "query": "What actually provides the electrons that replace those lost by chlorophyll during oxygenic photosynthesis?",
  "source_doc": "photosynthesis.pdf",
  "source_section": "Light-dependent reactions",
  "expected_snippet": "The chlorophyll molecule ultimately regains the electron it lost..."
}
```

> Note: `source_doc` is currently informational only — all documents are
> indexed together per strategy, and recall is evaluated against the combined
> store rather than scoped to a single source document.

## Running it

```bash
./mvnw clean package -DskipTests
java -jar target/ChunkBench-0.0.1-SNAPSHOT.jar
```

or directly with the Spring Boot plugin:

```bash
./mvnw spring-boot:run
```

This regenerates `results/comparison.md`. Sample output:

```
Strategy              | Recall@1    | Recall@3    | Recall@5    | Recall@10
----------------------|-------------|-------------|-------------|-------------
fixed-size            | 0.16        | 0.34        | 0.42        | 0.50
recursive-semantic    | 0.26        | 0.42        | 0.50        | 0.53
parent-document       | 0.29        | 0.45        | 0.55        | 0.63
```

`parent-document` outperforms the other two strategies at every k, followed by
`recursive-semantic`, with naive `fixed-size` chunking consistently the
weakest.

## Project structure

```
src/main/java/com/example/chunkbench/
├── ChunkBenchApplication.java      Spring Boot entry point
├── chunking/                       ChunkingStrategy + the three implementations
├── loading/                        PDF -> Document loading
├── indexing/                       Chunking + embedding into per-strategy vector stores
├── evaluation/                     Ground-truth model, RecallEvaluator, RecallResult
├── reporting/                      Console + markdown report writer
└── runner/                         ChunkBenchRunner — orchestrates the pipeline

src/main/resources/
├── application.properties
├── ground_truth.json               Query set used for recall evaluation
└── docs/                           Source PDFs indexed by the benchmark
```

## Adding a new strategy

1. Implement `ChunkingStrategy` (`chunk(Document)` + `name()`).
2. Add it to the `strategies` list in `ChunkBenchRunner`.
3. Re-run the benchmark — it's picked up automatically by indexing, evaluation,
   and the report.

## Tech stack

- Java 17, Spring Boot (`spring-boot-starter`, `CommandLineRunner`)
- [LangChain4j](https://github.com/langchain4j/langchain4j) for document
  splitting, embeddings, and in-memory vector store
- `AllMiniLmL6V2EmbeddingModel` — local ONNX embedding model, runs offline
- Apache PDFBox for PDF text extraction
- Jackson for ground-truth JSON parsing

---

# HybridSearch

A separate Spring Boot module (`HybridSearch/`, its own Maven project) that
holds chunking constant and instead compares **retrieval methods**: does
combining dense (vector) and sparse (keyword/BM25) search actually retrieve
the right passage more often than vector search alone?

It answers: *for queries that hinge on an exact term, a number, or a proper
name, does keyword search rescue what embedding search misses — without hurting
the cases embedding search already gets right?*

## How it works

On startup (`HybridSearchRunner`):

1. **Load** — every PDF in `src/main/resources/docs/` is parsed with PDFBox
   (`DocumentLoader`).
2. **Index once, search two ways** — `VectorIndexer` splits every document with
   a single recursive chunker (500 chars, 50 overlap — the strategy that won
   ChunkBench's comparison) and embeds the chunks into an in-memory vector
   store. `KeywordIndexer` builds a Lucene index (`BM25Similarity`) over the
   **exact same chunks**, tagged with the same `chunkId`, so both engines
   retrieve from identical units and are directly comparable.
3. **Compare three engines** (`SearchEngine` implementations) on every query in
   `test_queries.json`:
   - `vector-only` (`VectorSearchEngine`) — cosine similarity over embeddings.
   - `keyword-bm25` (`KeywordSearchEngine`) — Lucene BM25 term search.
   - `hybrid-rrf` (`HybridSearchEngine`) — fuses the two via Reciprocal Rank
     Fusion (see below).
4. **Evaluate** (`ComparisonEvaluator`) — for each query and engine, records the
   rank at which a chunk containing the expected snippet first appears in the
   top `TOP_K` (30) results, or `-1` ("not found").
5. **Report** — a side-by-side markdown table is written to
   `results/hybrid_comparison.md` (`SearchComparisonReportWriter`).

## How hybrid-rrf works

`HybridSearchEngine` doesn't compare raw scores across engines — cosine
similarity and BM25 scores live on different, non-comparable scales. Instead
it fuses by **rank position**:

1. Pull a candidate pool from each engine independently — `candidatePoolSize`
   (15), **not** the caller's requested `topK`.
2. Score every candidate with Reciprocal Rank Fusion:
   `score(chunk) += 1 / (RRF_K + rank_in_that_engine)`, with `RRF_K = 60` (the
   standard damping constant). A chunk found by **both** engines gets both
   contributions summed, so agreement between vector and keyword search is
   rewarded.
3. Sort by fused score, take the top `topK`, reassign 1-based ranks.

Because the candidate pool (15) is fixed independently of `topK` (30), a chunk
ranked, say, #20 by keyword search never enters the fusion at all — hybrid's
effective recall ceiling is the union of each engine's own top-15, not a
deeper joint ranking.

## Matching

Like ChunkBench, `ComparisonEvaluator` checks whether the expected snippet
appears inside a retrieved chunk's text — normalized first (whitespace
collapsed, hyphenated words rejoined across PDF line-wraps, numeric/lettered
citation markers like `[12]` or `[m]` stripped) so PDF extraction artifacts
don't masquerade as retrieval misses.

## A path quirk worth knowing

`HybridSearch/` has its own `src/main/resources/docs/` (copies of the same 3
PDFs) and its own `src/main/resources/test_queries.json` — currently just a
3-query smoke test. `HybridSearchRunner` resolves both paths **relative to the
process's working directory**, not the module. The full 36-query ground truth
that produces the checked-in `results/hybrid_comparison.md` actually lives at
the **repo root** (`src/main/resources/test_queries.json`), so the jar is run
from the repo root, not from inside `HybridSearch/`:

```bash
cd HybridSearch && ./mvnw clean package -DskipTests && cd ..
java -jar HybridSearch/target/HybridSearch-0.0.1-SNAPSHOT.jar
```

Running it from inside `HybridSearch/` instead will silently use the 3-query
stub file and write to `HybridSearch/results/` instead of the repo-root
`results/`.

## Current results (topK=30)

```
Hybrid outperformed vector-only on 14 / 36 queries.
```

5 queries are genuinely "not found" by all three engines — verified (by
checking the actual indexed 500-char chunks) to be real retrieval misses, not
matching-bug artifacts: the correct chunk exists in the index but isn't ranked
in any engine's top 15–30 for that query.

## Project structure

```
HybridSearch/src/main/java/com/example/hybridsearch/
├── HybridSearchApplication.java    Spring Boot entry point
├── config/                         EmbeddingConfig — AllMiniLmL6V2 bean
├── loading/                        PDF -> Document loading
├── indexing/                       VectorIndexer (embeddings) + KeywordIndexer (Lucene/BM25)
├── search/                         SearchEngine + vector/keyword/hybrid-rrf implementations
├── evaluation/                     TestQuery model, ComparisonEvaluator
├── reporting/                      SearchComparisonReportWriter
└── runner/                         HybridSearchRunner — orchestrates the pipeline

HybridSearch/src/main/resources/
├── application.properties
├── test_queries.json               3-query smoke test (see path quirk above)
└── docs/                           Source PDFs (copies of the ChunkBench docs)
```

## Tech stack

- Java 17, Spring Boot
- [LangChain4j](https://github.com/langchain4j/langchain4j) for chunking and
  embeddings (`AllMiniLmL6V2EmbeddingModel`, local ONNX, offline)
- [Apache Lucene](https://lucene.apache.org/) (`lucene-core`,
  `lucene-analysis-common`, `lucene-queryparser`) for BM25 keyword search
- Apache PDFBox for PDF text extraction
- Jackson for test-query JSON parsing