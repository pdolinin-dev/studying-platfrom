package ru.pdolinin.study.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.service.AssignmentService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Assignments")
public class AssignmentsController {
    private final AssignmentService service;

    @PostMapping("/lessons/{id}/assignments")
    public ResponseEntity<AssignmentView> create(@PathVariable @Positive long id,
                                                 @Valid @RequestBody AssignmentInput input) {
        AssignmentView created = service.create(id, input);
        return ResponseEntity.created(URI.create("/api/assignments/" + created.id())).body(created);
    }

    @GetMapping("/lessons/{id}/assignments")
    public List<AssignmentView> byLesson(@PathVariable @Positive long id) {
        return service.byLesson(id);
    }

    @GetMapping("/assignments/{id}")
    public AssignmentView assignment(@PathVariable @Positive long id) {
        return service.assignment(id);
    }

    @PutMapping("/assignments/{id}")
    public AssignmentView update(@PathVariable @Positive long id,
                                 @Valid @RequestBody AssignmentInput input) {
        return service.update(id, input);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id,
                       @RequestParam @Positive long teacherId) {
        service.delete(id, teacherId);
    }

    @PostMapping("/assignments/{id}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionView submit(@PathVariable @Positive long id,
                                 @Valid @RequestBody SubmissionInput input) {
        return service.submit(id, input);
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<SubmissionView> submissions(@PathVariable @Positive long id,
                                            @RequestParam @Positive long teacherId) {
        return service.byAssignment(id, teacherId);
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionView grade(@PathVariable @Positive long id,
                                @Valid @RequestBody GradeInput input) {
        return service.grade(id, input);
    }

    @GetMapping("/users/{id}/submissions")
    public List<SubmissionView> studentSubmissions(@PathVariable @Positive long id) {
        return service.byStudent(id);
    }
}
