package com.triagent.ingest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read -> split -> embed -> store.
 * Tika reads PDF, DOCX, Markdown and plain text; the splitter cuts the text into
 * ~800-token chunks; the vector store embeds each chunk (Ollama nomic-embed-text)
 * and saves it in PostgreSQL/pgvector.
 */
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(800)
            .withMinChunkSizeChars(200)
            .build();

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int ingest(Resource resource, String sourceName) {
        List<Document> docs = new TikaDocumentReader(resource).read();
        docs.forEach(d -> d.getMetadata().put("source", sourceName));

        List<Document> chunks = splitter.apply(docs);
        vectorStore.add(chunks);

        log.info("Ingested '{}' as {} chunks", sourceName, chunks.size());
        return chunks.size();
    }
}
