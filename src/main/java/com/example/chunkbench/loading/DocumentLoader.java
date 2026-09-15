package com.example.chunkbench.loading;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads every PDF in a directory into a LangChain4j Document,
 * tagging each with its source filename so recall checks can be scoped per document.
 */
public class DocumentLoader {

    private static final Logger log = LoggerFactory.getLogger(DocumentLoader.class);

    private DocumentLoader() {
    }

    public static List<Document> loadAllPdfs(String directoryPath) {
        List<Document> documents = new ArrayList<>();

        File dir = new File(directoryPath);
        File[] pdfFiles = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));

        if (pdfFiles == null || pdfFiles.length == 0) {
            throw new IllegalStateException("No PDF files found in: " + directoryPath);
        }

        for (File pdfFile : pdfFiles) {
            try {
                String text = extractText(pdfFile.toPath());
                Metadata metadata = new Metadata();
                metadata.put("fileName", pdfFile.getName());

                documents.add(Document.from(text, metadata));
                log.info("Loaded {} ({} chars)", pdfFile.getName(), text.length());
            } catch (IOException e) {
                log.error("Failed to load {}: {}", pdfFile.getName(), e.getMessage());
            }
        }
        return documents;
    }

    private static String extractText(Path pdfPath) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }
}
