# RerankSearch (Upskill M3)

Query expansion and cross-encoder re-ranking on top of the M2 hybrid search, in Java. It is also the
pipeline that M4 evaluates (`export` command).

```
question -> [expand] -> search each query -> RRF-fuse into candidate pool (20) -> [re-rank] -> top-k -> [answer]
              M3a        vector + BM25 (M2)         M2's RRF, reused               M3b                     LLM
```

| Technique | Class | What it improves |
|---|---|---|
| Multi-query expansion | `expand/MultiQueryExpander` | Recall: LLM rewrites the question N ways, results are fused |
| HyDE | `expand/HydeExpander` | Recall: LLM writes a hypothetical answer passage, used as an extra query |
| Cross-encoder re-ranking | `rerank/CrossEncoderReranker` | Precision: ms-marco-MiniLM-L-6-v2 (ONNX) re-scores the candidates |

## Setup

```bash
./scripts/download-reranker.sh     # 22 MB model + tokenizer into models/ (gitignored)
export ANTHROPIC_API_KEY=...       # only for expansion and answer generation
```

## Commands (run from this directory)

```bash
./mvnw -q test                                                   # 12 unit tests, no key needed
./mvnw -q exec:java -Dexec.args="compare"                        # before/after report -> results/rerank_comparison.md
./mvnw -q exec:java -Dexec.args='ask "Why does photosynthesis produce oxygen?"'
./mvnw -q exec:java -Dexec.args='ask "Why does photosynthesis produce oxygen?" --rerank off'
./mvnw -q exec:java -Dexec.args='ask "..." --expand hyde'        # or multi (needs key)
./mvnw -q exec:java -Dexec.args="export"                         # M4: writes ../RagasEval/results/answers.json
```

`compare` without a key evaluates `hybrid` vs `hybrid+rerank`. With a key it adds `multi-query+hybrid`,
`multi-query+hybrid+rerank`, `hyde+hybrid` and `hyde+hybrid+rerank`.

## Measured result (re-ranking only, 38 ground-truth queries, no key needed)

| Pipeline | Top-1 | Top-3 | Found in top 20 | MRR |
|---|---|---|---|---|
| hybrid | 11/38 | 17/38 | 27/38 | 0.396 |
| hybrid+rerank | 19/38 | 22/38 | 27/38 | 0.549 |

Five queries entered the top 3 and none left it; two queries got worse (listed in the report).
"Found in top 20" is unchanged: **re-ranking cannot surface a chunk retrieval never found**. The 11 queries
not found are the target of query expansion. Not yet measured: the expansion pipelines (need a key).
Some of the 11 may be unfindable for another reason: the expected sentence can straddle a chunk boundary.

## Layout

`loading/` PDF parsing - `index/SearchIndex` chunking + both indexes - `search/` engines + `RankFusion` -
`expand/` query expansion - `rerank/` re-rankers - `llm/` Claude wrapper - `pipeline/` the pipeline and answerers -
`eval/` metrics + report - `app/Main` CLI.
