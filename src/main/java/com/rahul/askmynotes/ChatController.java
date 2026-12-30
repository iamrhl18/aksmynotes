package com.rahul.askmynotes;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ChatController {
    private final ChatService service;

    ChatController(ChatService service) {
        this.service = service;
    }

    @PostMapping(value = "/ask", consumes = MediaType.TEXT_PLAIN_VALUE)
    RagResponse ask(@RequestBody String question) {
        return service.askFromNotes(question);
    }

    @PostMapping(value = "/chat", consumes = MediaType.TEXT_PLAIN_VALUE)
    String chat(@RequestBody String question) {
        return service.chat(question);
    }
}
