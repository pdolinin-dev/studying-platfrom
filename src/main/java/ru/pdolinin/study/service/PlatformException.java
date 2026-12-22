package ru.pdolinin.study.service;

import lombok.Getter;

@Getter
public class PlatformException extends RuntimeException {
    public enum Kind {
        NOT_FOUND, INVALID_INPUT, CONFLICT, FORBIDDEN
    }

    private final Kind kind;

    public PlatformException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }
}
