package com.example.hybridsearch.indexing;

import dev.langchain4j.data.segment.TextSegment;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * Builds a Lucene index (using BM25Similarity — the standard keyword-ranking
 * algorithm) over the SAME chunks produced for the vector index, so both
 * engines retrieve from identical units and results are directly comparable.
 */
@Component
public class KeywordIndexer {

    public Directory buildIndex(List<TextSegment> chunks) throws IOException{
        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        IndexWriterConfig config = new IndexWriterConfig();
        config.setSimilarity(new BM25Similarity());

        try(IndexWriter writer = new IndexWriter(directory,config)){
            for(TextSegment chunk: chunks){
                Document luceneDoc = new Document();
                String chunkId = chunk.metadata().getString("chunkId");

                luceneDoc.add(new StringField("chunkId", chunkId, Field.Store.YES));
                luceneDoc.add(new TextField("content", chunk.text(), Field.Store.YES));
                writer.addDocument(luceneDoc);
            }
        }
        return directory;
    }
}
