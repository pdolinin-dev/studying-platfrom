package ru.pdolinin.study.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.service.CourseService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Courses")
public class CoursesController {
    private final CourseService service;

    @GetMapping("/courses")
    public List<CourseView> courses() {
        return service.courses();
    }

    @PostMapping("/courses")
    public ResponseEntity<CourseView> create(@Valid @RequestBody CourseInput input) {
        CourseView created = service.create(input);
        return ResponseEntity.created(URI.create("/api/courses/" + created.id())).body(created);
    }

    @GetMapping("/courses/{id}")
    public CourseDetail course(@PathVariable @Positive long id) {
        return service.course(id);
    }

    @PutMapping("/courses/{id}")
    public CourseView update(@PathVariable @Positive long id,
                             @Valid @RequestBody CourseInput input) {
        return service.update(id, input);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        service.delete(id);
    }

    @PostMapping("/courses/{id}/modules")
    public ResponseEntity<ModuleView> addModule(@PathVariable @Positive long id,
                                                @Valid @RequestBody ModuleInput input) {
        ModuleView created = service.addModule(id, input);
        return ResponseEntity.created(URI.create("/api/modules/" + created.id())).body(created);
    }

    @GetMapping("/modules/{id}")
    public ModuleDetail module(@PathVariable @Positive long id) {
        return service.module(id);
    }

    @PutMapping("/modules/{id}")
    public ModuleView updateModule(@PathVariable @Positive long id,
                                   @Valid @RequestBody ModuleInput input) {
        return service.updateModule(id, input);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable @Positive long id) {
        service.deleteModule(id);
    }

    @PostMapping("/modules/{id}/lessons")
    public ResponseEntity<LessonView> addLesson(@PathVariable @Positive long id,
                                                @Valid @RequestBody LessonInput input) {
        LessonView created = service.addLesson(id, input);
        return ResponseEntity.created(URI.create("/api/lessons/" + created.id())).body(created);
    }

    @GetMapping("/lessons/{id}")
    public LessonView lesson(@PathVariable @Positive long id) {
        return service.lesson(id);
    }

    @PutMapping("/lessons/{id}")
    public LessonView updateLesson(@PathVariable @Positive long id,
                                   @Valid @RequestBody LessonInput input) {
        return service.updateLesson(id, input);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable @Positive long id) {
        service.deleteLesson(id);
    }
}
