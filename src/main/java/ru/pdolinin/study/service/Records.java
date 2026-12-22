package ru.pdolinin.study.service;

import org.springframework.data.jpa.repository.JpaRepository;

public final class Records {
    private Records() {
    }

    public static <T> T require(JpaRepository<T, Long> repository, long id, String label) {
        return repository.findById(id).orElseThrow(() -> missing(label, id));
    }

    static PlatformException missing(String label, long id) {
        return new PlatformException(PlatformException.Kind.NOT_FOUND, label + " " + id + " was not found");
    }

    static PlatformException invalid(String message) {
        return new PlatformException(PlatformException.Kind.INVALID_INPUT, message);
    }

    static PlatformException conflict(String message) {
        return new PlatformException(PlatformException.Kind.CONFLICT, message);
    }

    static PlatformException forbidden(String message) {
        return new PlatformException(PlatformException.Kind.FORBIDDEN, message);
    }
}
