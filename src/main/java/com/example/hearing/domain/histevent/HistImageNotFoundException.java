package com.example.hearing.domain.histevent;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class HistImageNotFoundException extends RuntimeException {
    public HistImageNotFoundException(Long imageId) {
        super("HistImage not found: " + imageId);
    }
}
