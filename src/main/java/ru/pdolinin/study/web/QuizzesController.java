package ru.pdolinin.study.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.service.QuizService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Quizzes")
public class QuizzesController {
    private final QuizService service;

    @PostMapping("/modules/{id}/quiz")
    public ResponseEntity<QuizView> create(@PathVariable @Positive long id,
                                           @Valid @RequestBody QuizInput input) {
        QuizView created = service.create(id, input);
        return ResponseEntity.created(URI.create("/api/quizzes/" + created.id())).body(created);
    }

    @GetMapping("/modules/{id}/quiz")
    public QuizView byModule(@PathVariable @Positive long id) {
        return service.byModule(id);
    }

    @GetMapping("/quizzes/{id}")
    public QuizView quiz(@PathVariable @Positive long id) {
        return service.quiz(id);
    }

    @PutMapping("/quizzes/{id}")
    public QuizView update(@PathVariable @Positive long id,
                           @Valid @RequestBody QuizInput input) {
        return service.update(id, input);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id,
                       @RequestParam @Positive long teacherId) {
        service.delete(id, teacherId);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResult take(@PathVariable @Positive long id,
                           @Valid @RequestBody QuizAttempt input) {
        return service.take(id, input);
    }

    @GetMapping("/quizzes/{id}/attempts")
    public List<QuizResult> byQuiz(@PathVariable @Positive long id,
                                   @RequestParam @Positive long teacherId) {
        return service.byQuiz(id, teacherId);
    }

    @GetMapping("/users/{id}/quiz-results")
    public List<QuizResult> byStudent(@PathVariable @Positive long id) {
        return service.byStudent(id);
    }
}
