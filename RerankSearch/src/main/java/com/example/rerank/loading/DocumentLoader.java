package com.example.rerank.loading;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Parses every PDF in a directory into a LangChain4j Document (same approach as M1/M2). */
public final class DocumentLoader {
    private DocumentLoader() {}

    public static List<Document> loadAllPdfs(String directory) throws IOException {
        File[] pdfs = new File(directory).listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));
        if (pdfs == null || pdfs.length == 0) {
            throw new IllegalStateException("No PDFs found in " + new File(directory).getAbsolutePath());
        }
        // Sorted so chunk ids are identical on every run (listFiles order is OS-dependent).
        Arrays.sort(pdfs, Comparator.comparing(File::getName));
        List<Document> docs = new ArrayList<>();
        for (File pdf : pdfs) {
            try (PDDocument pd = Loader.loadPDF(pdf)) {
                Metadata meta = new Metadata();
                meta.put("fileName", pdf.getName());
                docs.add(Document.from(new PDFTextStripper().getText(pd), meta));
            }
        }
        return docs;
    }
}
