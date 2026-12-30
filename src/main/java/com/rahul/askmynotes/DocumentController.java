package com.rahul.askmynotes;

import java.io.IOException;
import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
class DocumentController {
    private final DocumentService documents;

    DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Note upload(@RequestParam("file") MultipartFile file) throws IOException {
        return Note.decode(file.getOriginalFilename(), file.getBytes());
    }

    @PostMapping(value = "/chunks", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<String> chunks(@RequestParam("file") MultipartFile file) throws IOException {
        return documents.chunks(upload(file)).stream().map(Document::getText).toList();
    }

    @PostMapping(value = "/embeddings", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<float[]> embeddings(@RequestParam("file") MultipartFile file) throws IOException {
        return documents.embed(upload(file));
    }

    record StoreResult(String filename, int indexedChunks) {}

    @PostMapping(value = "/store", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    StoreResult store(@RequestParam("file") MultipartFile file) throws IOException {
        Note note = upload(file);
        return new StoreResult(note.filename(), documents.storeDocument(note));
    }

    @GetMapping("/search")
    List<ChatService.Passage> search(@RequestParam("question") String question) {
        return documents.search(question);
    }
}
