package ru.pdolinin.study;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.Course;
import ru.pdolinin.study.entity.CourseModule;
import ru.pdolinin.study.entity.EnrollmentStatus;
import ru.pdolinin.study.entity.Lesson;
import ru.pdolinin.study.entity.Role;
import ru.pdolinin.study.repository.CategoryRepository;
import ru.pdolinin.study.repository.CourseModuleRepository;
import ru.pdolinin.study.repository.CourseRepository;
import ru.pdolinin.study.repository.LessonRepository;
import ru.pdolinin.study.repository.UserRepository;
import ru.pdolinin.study.service.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(PlatformIntegrationTest.DatabaseConfiguration.class)
class PlatformIntegrationTest {
    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {
        @Bean
        @ServiceConnection
        PostgreSQLContainer<?> database() {
            return new PostgreSQLContainer<>("postgres:17-alpine");
        }
    }

    @Autowired private CatalogService catalog;
    @Autowired private CourseService courses;
    @Autowired private EnrollmentService enrollments;
    @Autowired private AssignmentService assignments;
    @Autowired private QuizService quizzes;
    @Autowired private CourseRepository courseRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private CourseModuleRepository moduleRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;

    private String suffix;
    private long teacher;
    private long student;
    private long category;
    private long tag;
    private long course;
    private long module;
    private long lesson;

    @BeforeEach
    void seedCourse() {
        suffix = UUID.randomUUID().toString();
        teacher = catalog.createUser(new UserInput("Teacher", "teacher-" + suffix + "@example.test", Role.TEACHER)).id();
        student = catalog.createUser(new UserInput("Student", "student-" + suffix + "@example.test", Role.STUDENT)).id();
        category = catalog.createCategory(new NameInput("Databases " + suffix)).id();
        tag = catalog.createTag(new NameInput("Hibernate " + suffix)).id();
        course = courses.create(new CourseInput("ORM", "Persistence fundamentals", category, teacher, Set.of(tag))).id();
        module = courses.addModule(course, new ModuleInput("Mappings", "Entity relationships", 1)).id();
        lesson = courses.addLesson(module, new LessonInput("Keys", "Primary and foreign keys", null, 1)).id();
    }

    @Test
    void buildsFifteenEntitiesAndCourseTagJoinTable() {
        assertThat(entityManagerFactory.getMetamodel().getEntities()).hasSize(15);
        assertThat(jdbc.queryForObject("select count(*) from course_tag where course_id = ? and tag_id = ?",
                Integer.class, course, tag)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from information_schema.table_constraints "
                + "where constraint_type = 'FOREIGN KEY' and table_name = 'course_tag'", Integer.class)).isEqualTo(2);
    }

    @Test
    void cascadePersistsCourseStructureThroughRepository() {
        Long saved = transactions.execute(status -> {
            Course draft = new Course();
            draft.setTitle("Cascade draft");
            draft.setDescription("Saved as one graph");
            draft.setTeacher(userRepository.getReferenceById(teacher));
            draft.setCategory(categoryRepository.getReferenceById(category));

            CourseModule chapter = new CourseModule();
            chapter.setTitle("Chapter");
            chapter.setPosition(1);
            draft.addModule(chapter);

            Lesson child = new Lesson();
            child.setTitle("Cascade lesson");
            child.setContent("Persisted via the owning graph");
            child.setPosition(1);
            chapter.addLesson(child);
            return courseRepository.saveAndFlush(draft).getId();
        });

        assertThat(courses.course(saved).modules().get(0).lessons())
                .extracting(LessonView::title).containsExactly("Cascade lesson");
    }

    @Test
    void readsAndUpdatesCourseAndContent() {
        courses.update(course, new CourseInput("Hibernate", "Updated", category, teacher, Set.of()));
        courses.updateModule(module, new ModuleInput("Relationships", "Updated", 2));
        courses.updateLesson(lesson, new LessonInput("Primary keys", "Updated content", null, 3));

        CourseDetail read = courses.course(course);
        assertThat(read.course().title()).isEqualTo("Hibernate");
        assertThat(read.course().tags()).isEmpty();
        assertThat(read.modules().get(0).module().position()).isEqualTo(2);
        assertThat(read.modules().get(0).lessons().get(0).content()).isEqualTo("Updated content");
    }

    @Test
    void deletesCourseAndOwnedContentWhileKeepingCatalog() {
        long assignment = addAssignment();
        long quiz = addQuiz().id();

        courses.delete(course);

        assertThat(courseRepository.findById(course)).isEmpty();
        assertThat(moduleRepository.findById(module)).isEmpty();
        assertThat(lessonRepository.findById(lesson)).isEmpty();
        assertThatThrownBy(() -> assignments.assignment(assignment)).isInstanceOf(PlatformException.class);
        assertThatThrownBy(() -> quizzes.quiz(quiz)).isInstanceOf(PlatformException.class);
        assertThat(categoryRepository.findById(category)).isPresent();
        assertThat(catalog.tags()).extracting(NamedView::id).contains(tag);
    }

    @Test
    void deletesIndividualLessonModuleAndQuiz() {
        QuizView quiz = addQuiz();
        quizzes.delete(quiz.id(), teacher);
        assertThatThrownBy(() -> quizzes.byModule(module)).isInstanceOf(PlatformException.class);

        courses.deleteLesson(lesson);
        assertThat(lessonRepository.findById(lesson)).isEmpty();
        courses.deleteModule(module);
        assertThat(courses.course(course).modules()).isEmpty();
    }

    @Test
    void demonstratesLazyFailureOutsideTransactionAndSafeDto() {
        Course detached = transactions.execute(status -> courseRepository.findById(course).orElseThrow());

        assertThat(Hibernate.isInitialized(detached.getModules())).isFalse();
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
        assertThat(courses.course(course).modules().get(0).lessons()).extracting(LessonView::id).containsExactly(lesson);
    }

    @Test
    void enrollsListsUpdatesAndUnenrolls() {
        enrollments.enroll(course, student);
        assertThat(enrollments.byCourse(course)).extracting(view -> view.student().id()).containsExactly(student);
        assertThat(enrollments.byStudent(student)).extracting(EnrollmentView::courseId).containsExactly(course);

        enrollments.update(course, student, EnrollmentStatus.COMPLETED);
        assertThat(enrollments.byStudent(student)).extracting(EnrollmentView::status)
                .containsExactly(EnrollmentStatus.COMPLETED);

        enrollments.unenroll(course, student);
        assertThat(enrollments.byStudent(student)).isEmpty();
    }

    @Test
    void preventsDuplicateEnrollmentAndDeletionWithHistory() {
        enrollments.enroll(course, student);

        assertThatThrownBy(() -> enrollments.enroll(course, student)).hasMessageContaining("already enrolled");
        assertThatThrownBy(() -> courses.delete(course)).hasMessageContaining("learning history");
        assertThat(courseRepository.findById(course)).isPresent();
    }

    @Test
    void rejectsWrongRoles() {
        assertThatThrownBy(() -> enrollments.enroll(course, teacher)).hasMessageContaining("STUDENT");
        assertThatThrownBy(() -> courses.create(new CourseInput("Wrong", "Description", category, student, Set.of())))
                .hasMessageContaining("TEACHER");
    }

    @Test
    void createsGradesAndListsSubmission() {
        enrollments.enroll(course, student);
        long assignment = addAssignment();

        SubmissionView initial = assignments.submit(assignment, new SubmissionInput(student, "My solution"));
        assertThat(initial.score()).isNull();
        assignments.grade(initial.id(), new GradeInput(teacher, 8, "Good work"));

        assertThat(assignments.byStudent(student)).extracting(SubmissionView::score).containsExactly(8);
        assertThat(assignments.byAssignment(assignment, teacher)).extracting(SubmissionView::feedback)
                .containsExactly("Good work");
    }

    @Test
    void rejectsSubmissionWithoutEnrollmentDuplicatesAndOutOfRangeGrades() {
        long assignment = addAssignment();
        SubmissionInput answer = new SubmissionInput(student, "My solution");
        assertThatThrownBy(() -> assignments.submit(assignment, answer)).hasMessageContaining("enroll");

        enrollments.enroll(course, student);
        long submission = assignments.submit(assignment, answer).id();
        assertThatThrownBy(() -> assignments.submit(assignment, answer)).hasMessageContaining("already submitted");
        assertThatThrownBy(() -> assignments.grade(submission, new GradeInput(teacher, 11, null)))
                .hasMessageContaining("maximum");
        enrollments.unenroll(course, student);
        assertThatThrownBy(() -> courses.delete(course)).hasMessageContaining("learning history");
    }

    @Test
    void rejectsLateSubmission() {
        enrollments.enroll(course, student);
        long expired = assignments.create(lesson, new AssignmentInput(teacher, "Expired", "Past deadline",
                Instant.now().minus(1, ChronoUnit.DAYS), 10)).id();

        assertThatThrownBy(() -> assignments.submit(expired, new SubmissionInput(student, "Late")))
                .hasMessageContaining("deadline");
    }

    @Test
    void storesMultipleQuizAttemptsAndPreservesScoringHistory() {
        enrollments.enroll(course, student);
        QuizView quiz = addQuiz();
        QuestionView question = quiz.questions().get(0);

        quizzes.take(quiz.id(), new QuizAttempt(student, Map.of(question.id(), question.options().get(0).id())));
        quizzes.take(quiz.id(), new QuizAttempt(student, Map.of(question.id(), question.options().get(1).id())));

        assertThat(quizzes.byStudent(student)).extracting(QuizResult::score).containsExactly(1, 0);
        assertThat(quizzes.byQuiz(quiz.id(), teacher)).extracting(QuizResult::maxScore).containsExactly(1, 1);
        assertThatThrownBy(() -> quizzes.update(quiz.id(), quizInput())).hasMessageContaining("recorded attempts");
    }

    @Test
    void validatesQuizDefinitionAndAnswerOwnership() {
        enrollments.enroll(course, student);
        QuizInput invalid = new QuizInput(teacher, "Invalid quiz", List.of(new QuestionInput("No correct option",
                List.of(new OptionInput("A", false), new OptionInput("B", false)))));
        assertThatThrownBy(() -> quizzes.create(module, invalid)).hasMessageContaining("exactly one correct");

        QuizView quiz = addQuiz();
        QuestionView question = quiz.questions().get(0);
        assertThatThrownBy(() -> quizzes.take(quiz.id(), new QuizAttempt(student, Map.of(question.id(), Long.MAX_VALUE))))
                .hasMessageContaining("selected option");
        assertThat(quizzes.byStudent(student)).isEmpty();
    }

    @Test
    void replacesQuizDefinitionBeforeAttempts() {
        QuizView original = addQuiz();
        QuizView updated = quizzes.update(original.id(), new QuizInput(teacher, "Updated",
                List.of(new QuestionInput("New question", List.of(new OptionInput("One", true),
                        new OptionInput("Two", false))))));

        assertThat(updated.questions()).extracting(QuestionView::text).containsExactly("New question");
        assertThat(quizzes.quiz(original.id()).questions().get(0).id()).isNotEqualTo(original.questions().get(0).id());
    }

    @Test
    void managesProfileAndReview() {
        catalog.saveProfile(student, new ProfileInput("First bio", null));
        catalog.saveProfile(student, new ProfileInput("Updated bio", null));
        assertThat(catalog.profile(student).bio()).isEqualTo("Updated bio");

        enrollments.enroll(course, student);
        enrollments.addReview(course, new ReviewInput(student, 4, "Great lessons"));
        assertThat(enrollments.reviews(course)).extracting(ReviewView::rating).containsExactly(4);
        catalog.deleteProfile(student);
        assertThatThrownBy(() -> catalog.profile(student)).isInstanceOf(PlatformException.class);
    }

    @Test
    void exposesRestContractAndCentralizedErrors() throws Exception {
        mvc.perform(get("/api/courses/{id}", course))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].lessons[0].title").value("Keys"));
        mvc.perform(get("/api/courses/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
        mvc.perform(get("/api/courses/0")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/users").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());

        String enrollment = "{\"studentId\":" + student + "}";
        mvc.perform(post("/api/courses/{id}/enrollments", course).contentType("application/json").content(enrollment))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/courses/{id}/enrollments", course).contentType("application/json").content(enrollment))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("The student is already enrolled"));

        String user = "{\"name\":\"API User\",\"email\":\"api-" + suffix + "@example.test\",\"role\":\"STUDENT\"}";
        mvc.perform(post("/api/users").contentType("application/json").content(user))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
    }

    @Test
    void publishesOpenApiWithoutCorrectAnswerFlagsInQuizView() throws Exception {
        QuizView quiz = addQuiz();
        mvc.perform(get("/api/quizzes/{id}", quiz.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/courses']").exists());
    }

    private long addAssignment() {
        return assignments.create(lesson, new AssignmentInput(teacher, "JPA Assignment", "Submit an entity mapping",
                Instant.now().plus(1, ChronoUnit.DAYS), 10)).id();
    }

    private QuizView addQuiz() {
        return quizzes.create(module, quizInput());
    }

    private QuizInput quizInput() {
        return new QuizInput(teacher, "Quiz",
                List.of(new QuestionInput("Which annotation marks a primary key?", List.of(
                        new OptionInput("@Id", true), new OptionInput("@Column", false)))));
    }
}
