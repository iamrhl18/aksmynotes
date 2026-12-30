package com.rahul.askmynotes;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class RequestErrors {
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidInput(IllegalArgumentException ignored) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Supply a nonempty UTF-8 .txt file or a question of 1 to 2000 characters.");
    }
}
