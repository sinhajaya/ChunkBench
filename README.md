# ChunkBench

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