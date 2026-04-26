package com.example.hearing.domain.histevent;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class HistEventNotFoundException extends RuntimeException {
    public HistEventNotFoundException(Long id) {
        super("HistEvent not found: " + id);
    }
}
