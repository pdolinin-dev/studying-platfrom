package ru.pdolinin.study.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.service.EnrollmentService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Enrollments")
public class EnrollmentsController {
    private final EnrollmentService service;

    @PostMapping("/courses/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentView enroll(@PathVariable @Positive long id,
                                 @Valid @RequestBody EnrollmentInput input) {
        return service.enroll(id, input.studentId());
    }

    @PutMapping("/courses/{id}/enrollments/{studentId}")
    public EnrollmentView update(@PathVariable @Positive long id,
                                 @PathVariable @Positive long studentId,
                                 @Valid @RequestBody EnrollmentUpdate input) {
        return service.update(id, studentId, input.status());
    }

    @DeleteMapping("/courses/{id}/enrollments/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable @Positive long id,
                         @PathVariable @Positive long studentId) {
        service.unenroll(id, studentId);
    }

    @GetMapping("/courses/{id}/enrollments")
    public List<EnrollmentView> byCourse(@PathVariable @Positive long id) {
        return service.byCourse(id);
    }

    @GetMapping("/users/{id}/enrollments")
    public List<EnrollmentView> byStudent(@PathVariable @Positive long id) {
        return service.byStudent(id);
    }

    @PostMapping("/courses/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewView addReview(@PathVariable @Positive long id,
                                @Valid @RequestBody ReviewInput input) {
        return service.addReview(id, input);
    }

    @GetMapping("/courses/{id}/reviews")
    public List<ReviewView> reviews(@PathVariable @Positive long id) {
        return service.reviews(id);
    }
}
