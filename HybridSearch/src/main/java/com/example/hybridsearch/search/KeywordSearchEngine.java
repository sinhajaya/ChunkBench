package com.example.hybridsearch.search;

import com.example.hybridsearch.model.ScoredChunk;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.store.Directory;

import java.util.ArrayList;
import java.util.List;

public class KeywordSearchEngine implements SearchEngine {

    private final Directory luceneIndex;

    public KeywordSearchEngine(Directory luceneIndex) {
        this.luceneIndex = luceneIndex;
    }

    @Override
    public List<ScoredChunk> search(String queryText, int topK) throws Exception {
        try (DirectoryReader reader = DirectoryReader.open(luceneIndex)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new BM25Similarity());

            QueryParser parser = new QueryParser("content", new StandardAnalyzer());
            Query query = parser.parse(queryText);

            TopDocs topDocs = searcher.search(query, topK);

            List<ScoredChunk> scoredChunks = new ArrayList<>();
            int rank = 1;
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                org.apache.lucene.document.Document luceneDoc = searcher.doc(scoreDoc.doc);
                String chunkId = luceneDoc.get("chunkId");
                String text = luceneDoc.get("content");
                scoredChunks.add(new ScoredChunk(chunkId, text, scoreDoc.score, rank++));
            }
            return scoredChunks;
        }
    }

    @Override
    public String name() {
        return "keyword-bm25";
    }
}