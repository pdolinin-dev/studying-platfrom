package ru.pdolinin.study.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.pdolinin.study.entity.EnrollmentStatus;
import ru.pdolinin.study.entity.Role;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PlatformDtos {
    private PlatformDtos() {
    }

    public record UserInput(@NotBlank @Size(max = 120) String name,
                            @NotBlank @Email @Size(max = 254) String email,
                            @NotNull Role role) {
    }

    public record UserView(long id, String name, String email, Role role) {
    }

    public record ProfileInput(@Size(max = 10000) String bio, @Size(max = 2048) String avatarUrl) {
    }

    public record ProfileView(long userId, String bio, String avatarUrl) {
    }

    public record NameInput(@NotBlank @Size(max = 100) String name) {
    }

    public record NamedView(long id, String name) {
    }

    public record CourseInput(@NotBlank @Size(max = 150) String title,
                              @NotBlank @Size(max = 20000) String description,
                              @NotNull @Positive Long categoryId, @NotNull @Positive Long teacherId,
                              Set<@NotNull @Positive Long> tagIds) {
    }

    public record CourseView(long id, String title, String description, long categoryId, long teacherId,
                             List<NamedView> tags) {
    }

    public record CourseDetail(CourseView course, List<ModuleDetail> modules) {
    }

    public record ModuleInput(@NotBlank @Size(max = 150) String title, @Size(max = 20000) String description,
                              @NotNull @Positive Integer position) {
    }

    public record ModuleView(long id, long courseId, String title, String description, int position) {
    }

    public record ModuleDetail(ModuleView module, List<LessonView> lessons) {
    }

    public record LessonInput(@NotBlank @Size(max = 150) String title,
                              @NotBlank @Size(max = 30000) String content, @Size(max = 2048) String videoUrl,
                              @NotNull @Positive Integer position) {
    }

    public record LessonView(long id, long moduleId, String title, String content, String videoUrl, int position) {
    }

    public record EnrollmentInput(@NotNull @Positive Long studentId) {
    }

    public record EnrollmentUpdate(@NotNull EnrollmentStatus status) {
    }

    public record EnrollmentView(long id, UserView student, long courseId, String courseTitle,
                                 Instant enrolledAt, EnrollmentStatus status) {
    }

    public record ReviewInput(@NotNull @Positive Long studentId, @NotNull @Min(1) @Max(5) Integer rating,
                              @NotBlank @Size(max = 5000) String comment) {
    }

    public record ReviewView(long id, long courseId, long studentId, int rating, String comment, Instant createdAt) {
    }

    public record AssignmentInput(@NotNull @Positive Long teacherId, @NotBlank @Size(max = 150) String title,
                                  @NotBlank @Size(max = 20000) String description, @NotNull Instant dueAt,
                                  @NotNull @Positive Integer maxScore) {
    }

    public record AssignmentView(long id, long lessonId, String title, String description, Instant dueAt, int maxScore) {
    }

    public record SubmissionInput(@NotNull @Positive Long studentId, @NotBlank @Size(max = 30000) String content) {
    }

    public record GradeInput(@NotNull @Positive Long teacherId, @NotNull @Min(0) Integer score,
                             @Size(max = 10000) String feedback) {
    }

    public record SubmissionView(long id, long assignmentId, long studentId, Instant submittedAt,
                                 String content, Integer score, String feedback) {
    }

    public record QuizInput(@NotNull @Positive Long teacherId, @NotBlank @Size(max = 150) String title,
                            @NotEmpty @Size(max = 100) List<@NotNull @Valid QuestionInput> questions) {
    }

    public record QuestionInput(@NotBlank @Size(max = 5000) String text,
                                @NotNull @Size(min = 2, max = 10) List<@NotNull @Valid OptionInput> options) {
    }

    public record OptionInput(@NotBlank @Size(max = 500) String text, @NotNull Boolean correct) {
    }

    public record QuizView(long id, long moduleId, String title, List<QuestionView> questions) {
    }

    public record QuestionView(long id, String text, List<OptionView> options) {
    }

    public record OptionView(long id, String text) {
    }

    public record QuizAttempt(@NotNull @Positive Long studentId,
                              @Size(max = 100) @NotNull Map<@Positive Long, @NotNull @Positive Long> answers) {
    }

    public record QuizResult(long id, long quizId, long studentId, int score, int maxScore, Instant takenAt) {
    }
}
