package com.rahul.askmynotes;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public record Note(String filename, String text) {
    static Note decode(String name, byte[] bytes) {
        String path = name == null ? "" : name.replace('\\', '/');
        String filename = path.substring(path.lastIndexOf('/') + 1);
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".txt") || filename.length() <= 4
                || filename.length() > 180 || filename.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Choose a .txt file.");
        }
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes))
                    .toString().replaceFirst("^\uFEFF", "").strip();
            if (text.isBlank() || text.indexOf(0) >= 0) {
                throw new IllegalArgumentException("Choose a non-empty text file.");
            }
            return new Note(filename, text);
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("Use UTF-8 text.");
        }
    }
}
