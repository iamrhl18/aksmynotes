package com.rahul.askmynotes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

class DocumentServiceTest {
    private final VectorStore store = mock(VectorStore.class);
    private final DocumentService service = new DocumentService(mock(EmbeddingModel.class), store);

    @Test
    void preservesFilenameAfterSplitting() {
        var chunks = service.chunks(new Note("test.txt", "Spring Boot is a Java framework. ".repeat(25)));
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(d -> "test.txt".equals(d.getMetadata().get("filename"))));
    }

    @Test
    void usesConfiguredSearchLimitsAndReturnsScores() {
        var doc = Document.builder().text("A sample note").metadata("filename", "a.txt").score(0.8).build();
        when(store.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));
        var hits = service.search("sample");
        var request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(store).similaritySearch(request.capture());
        assertEquals(3, request.getValue().getTopK());
        assertEquals(0.35, request.getValue().getSimilarityThreshold(), 0.0001);
        assertEquals(List.of(new ChatService.Passage("a.txt", "A sample note", 0.8)), hits);
    }
}
