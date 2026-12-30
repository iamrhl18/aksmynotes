package com.rahul.askmynotes;

import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
class DocumentService {
    private final EmbeddingModel embeddings;
    private final VectorStore store;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(40).withChunkOverlap(5).withMinChunkSizeChars(10)
            .withMinChunkLengthToEmbed(1).withMaxNumChunks(1000).withKeepSeparator(true)
            .build();

    DocumentService(EmbeddingModel embeddings, VectorStore store) {
        this.embeddings = embeddings;
        this.store = store;
    }

    List<Document> chunks(Note note) {
        Document source = new Document(note.text(), Map.of("filename", note.filename()));
        List<Document> chunks = splitter.split(List.of(source));
        if (chunks.isEmpty() || chunks.size() >= 1000) {
            throw new IllegalArgumentException("Use a note that fits in 1 to 999 chunks.");
        }
        return chunks;
    }

    List<float[]> embed(Note note) {
        return chunks(note).stream().map(chunk -> embeddings.embed(chunk.getText())).toList();
    }

    int storeDocument(Note note) {
        List<Document> chunks = chunks(note);
        store.add(chunks);
        return chunks.size();
    }

    List<ChatService.Passage> search(String query) {
        SearchRequest request = SearchRequest.builder().query(ChatService.validate(query))
                .topK(ChatService.TOP_K).similarityThreshold(ChatService.CUTOFF).build();
        return store.similaritySearch(request).stream()
                .map(doc -> new ChatService.Passage((String) doc.getMetadata().get("filename"),
                        doc.getText(), doc.getScore() == null ? 0.0 : doc.getScore()))
                .toList();
    }
}
