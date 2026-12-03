package com.example.rerank.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.store.Directory;

import java.util.ArrayList;
import java.util.List;

public class KeywordSearchEngine implements SearchEngine {
    private final Directory index;

    public KeywordSearchEngine(Directory index) { this.index = index; }

    @Override
    public List<ScoredChunk> search(String queryText, int topK) throws Exception {
        try (DirectoryReader reader = DirectoryReader.open(index)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new BM25Similarity());
            // Escape: expanded queries are LLM-written free text (HyDE passages contain
            // colons, quotes, parentheses...) and would otherwise crash Lucene's query parser.
            Query query = new QueryParser("content", new StandardAnalyzer()).parse(QueryParser.escape(queryText));
            List<ScoredChunk> out = new ArrayList<>();
            int rank = 1;
            for (ScoreDoc sd : searcher.search(query, topK).scoreDocs) {
                Document d = searcher.doc(sd.doc);
                out.add(new ScoredChunk(d.get("chunkId"), d.get("content"), d.get("fileName"), sd.score, rank++));
            }
            return out;
        }
    }

    @Override
    public String name() { return "keyword-bm25"; }
}
