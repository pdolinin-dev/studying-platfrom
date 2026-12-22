package ru.pdolinin.study.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.service.CatalogService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Catalog")
public class CatalogController {
    private final CatalogService service;

    @GetMapping("/users")
    public List<UserView> users() {
        return service.users();
    }

    @PostMapping("/users")
    public ResponseEntity<UserView> createUser(@Valid @RequestBody UserInput input) {
        UserView created = service.createUser(input);
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }

    @GetMapping("/users/{id}")
    public UserView user(@PathVariable @Positive long id) {
        return service.user(id);
    }

    @PutMapping("/users/{id}")
    public UserView updateUser(@PathVariable @Positive long id,
                               @Valid @RequestBody UserInput input) {
        return service.updateUser(id, input);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable @Positive long id) {
        service.deleteUser(id);
    }

    @GetMapping("/users/{id}/profile")
    public ProfileView profile(@PathVariable @Positive long id) {
        return service.profile(id);
    }

    @PutMapping("/users/{id}/profile")
    public ProfileView saveProfile(@PathVariable @Positive long id,
                                   @Valid @RequestBody ProfileInput input) {
        return service.saveProfile(id, input);
    }

    @DeleteMapping("/users/{id}/profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProfile(@PathVariable @Positive long id) {
        service.deleteProfile(id);
    }

    @GetMapping("/categories")
    public List<NamedView> categories() {
        return service.categories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedView createCategory(@Valid @RequestBody NameInput input) {
        return service.createCategory(input);
    }

    @PutMapping("/categories/{id}")
    public NamedView updateCategory(@PathVariable @Positive long id,
                                    @Valid @RequestBody NameInput input) {
        return service.updateCategory(id, input);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable @Positive long id) {
        service.deleteCategory(id);
    }

    @GetMapping("/tags")
    public List<NamedView> tags() {
        return service.tags();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedView createTag(@Valid @RequestBody NameInput input) {
        return service.createTag(input);
    }

    @PutMapping("/tags/{id}")
    public NamedView updateTag(@PathVariable @Positive long id,
                               @Valid @RequestBody NameInput input) {
        return service.updateTag(id, input);
    }

    @DeleteMapping("/tags/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTag(@PathVariable @Positive long id) {
        service.deleteTag(id);
    }
}
