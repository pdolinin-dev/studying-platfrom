package ru.pdolinin.study.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.Role;
import ru.pdolinin.study.repository.UserRepository;
import ru.pdolinin.study.service.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "platform.demo-data", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
class DemoData implements ApplicationRunner {
    private static final String DEMO_TEACHER_EMAIL = "teacher@example.test";

    private final UserRepository users;
    private final CatalogService catalog;
    private final CourseService courses;
    private final EnrollmentService enrollments;
    private final AssignmentService assignments;
    private final QuizService quizzes;

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (users.existsByEmail(DEMO_TEACHER_EMAIL)) {
            return;
        }

        long teacher = catalog.createUser(new UserInput("ORM Teacher", DEMO_TEACHER_EMAIL, Role.TEACHER)).id();
        long student = catalog.createUser(new UserInput("ORM Student", "student@example.test", Role.STUDENT)).id();
        catalog.saveProfile(student, new ProfileInput("Learning relational persistence with JPA.", null));
        long category = catalog.createCategory(new NameInput("Databases")).id();
        long tag = catalog.createTag(new NameInput("Hibernate")).id();
        long course = courses.create(new CourseInput("Hibernate Fundamentals", "Mappings, queries and transactions.",
                category, teacher, Set.of(tag))).id();

        long mapping = courses.addModule(course, new ModuleInput("Entity Mapping", "JPA entities and relationships.", 1)).id();
        long fetching = courses.addModule(course, new ModuleInput("Fetching Data", "Working with lazy relationships.", 2)).id();
        long lesson = courses.addLesson(mapping, new LessonInput("Entities and Keys",
                "Map a POJO to a relational table and choose its primary key.", null, 1)).id();
        courses.addLesson(fetching, new LessonInput("Lazy Collections",
                "Load the necessary collection within a transaction.", null, 1));
        enrollments.enroll(course, student);

        long assignment = assignments.create(lesson, new AssignmentInput(teacher, "Map an Entity",
                "Explain how @Entity and @Id define the mapping.", Instant.now().plus(30, ChronoUnit.DAYS), 10)).id();
        long submission = assignments.submit(assignment, new SubmissionInput(student,
                "@Entity declares a persistent class. @Id marks its primary key.")).id();
        assignments.grade(submission, new GradeInput(teacher, 9, "Correct. Consider adding an ID generation strategy."));

        QuizView quiz = quizzes.create(mapping, new QuizInput(teacher, "Entity Mapping Check",
                List.of(new QuestionInput("Which annotation marks a primary key?", List.of(
                        new OptionInput("@Id", true),
                        new OptionInput("@Column", false))))));
        QuestionView question = quiz.questions().get(0);
        quizzes.take(quiz.id(), new QuizAttempt(student, Map.of(question.id(), question.options().get(0).id())));
        enrollments.addReview(course, new ReviewInput(student, 5, "Clear examples of ORM mappings."));

        log.info("Seeded demonstration course {} with teacher {} and student {}", course, teacher, student);
    }
}
