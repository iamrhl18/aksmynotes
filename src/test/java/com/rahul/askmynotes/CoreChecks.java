package com.rahul.askmynotes;

import static java.nio.charset.StandardCharsets.UTF_8;
import com.rahul.askmynotes.ChatService.Passage;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Offline checks. Can be run directly with Java 21, or by Maven through CoreTest. */
public final class CoreChecks {
    public static void main(String[] args) {
        uploads();
        retrieval();
        missingEvidence();
        chat();
        System.out.println("Passed upload, retrieval, missing evidence and direct chat checks.");
    }

    static void uploads() {
        Note note = Note.decode("C:\\notes\\java.TXT", "  café नमस्ते  ".getBytes(UTF_8));
        check(note.filename().equals("java.TXT"), "Discard client path");
        check(note.text().equals("café नमस्ते"), "Preserve UTF-8");
        invalid(() -> Note.decode("a.txt", new byte[]{(byte) 0xFF}));
        invalid(() -> Note.decode("a.txt", new byte[]{0, 1}));
        invalid(() -> Note.decode("a.pdf", "text".getBytes(UTF_8)));
        invalid(() -> Note.decode(null, new byte[0]));
        invalid(() -> Note.decode("a.txt", "  ".getBytes(UTF_8)));
    }

    static void retrieval() {
        var calls = new AtomicInteger();
        var service = new ChatService(q -> List.of(
                new Passage("project.txt", "Rahul built CareerConnect.", 0.95),
                new Passage("project.txt", "It aggregates jobs.", 0.71),
                new Passage("stack.txt", "Spring Boot", 0.35),
                new Passage("extra.txt", "unused", 0.35)), (system, prompt) -> {
            calls.incrementAndGet();
            check(prompt.contains("Who built CareerConnect?"), "Include the question");
            check(prompt.contains("Rahul built") && prompt.contains("Spring Boot"), "Include cutoff match");
            check(!prompt.contains("unused"), "Cap at three passages");
            return " Rahul ";
        });
        var result = service.askFromNotes("  Who built CareerConnect?  ");
        check(result.question().equals("Who built CareerConnect?"), "Trim question");
        check(calls.get() == 1 && result.answer().equals("Rahul"), "Single model call");
        check(result.retrievedSources().equals(List.of("project.txt", "stack.txt")), "Distinct sources");
    }

    static void missingEvidence() {
        var service = new ChatService(q -> q.equals("empty") ? List.of() :
                List.of(new Passage("unrelated.txt", "Other content", 0.349)),
                (system, prompt) -> { throw new AssertionError("Unexpected model call"); });
        for (String query : List.of("empty", "below cutoff")) {
            var result = service.askFromNotes(query);
            check(result.answer().equals(ChatService.MISSING), "Return missing answer");
            check(result.retrievedSources().isEmpty(), "No unrelated sources");
        }
        invalid(() -> service.askFromNotes("  "));
        invalid(() -> service.askFromNotes("x".repeat(2001)));
    }

    static void chat() {
        var service = new ChatService(q -> { throw new AssertionError("Unexpected retrieval"); },
                (system, prompt) -> "Received " + prompt);
        check(service.chat("hello").equals("Received hello"), "Direct chat");
    }

    private static void invalid(Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("Expected invalid input to be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
