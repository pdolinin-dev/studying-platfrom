package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.Course;
import ru.pdolinin.study.entity.CourseModule;
import ru.pdolinin.study.entity.Lesson;
import ru.pdolinin.study.entity.Role;
import ru.pdolinin.study.entity.Tag;
import ru.pdolinin.study.repository.*;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {
    private final CourseRepository courses;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final EnrollmentRepository enrollments;
    private final SubmissionRepository submissions;
    private final QuizSubmissionRepository results;
    private final CourseReviewRepository reviews;
    private final CourseAccess access;

    public List<CourseView> courses() {
        return courses.findAll(Sort.by("id")).stream().map(CourseService::courseView).toList();
    }

    public CourseDetail course(long id) {
        Course course = Records.require(courses, id, "Course");
        List<ModuleDetail> structure = course.getModules().stream().map(CourseService::moduleDetail).toList();
        return new CourseDetail(courseView(course), structure);
    }

    @Transactional
    public CourseView create(CourseInput input) {
        Course course = new Course();
        applyCourse(course, input);
        return courseView(courses.save(course));
    }

    @Transactional
    public CourseView update(long id, CourseInput input) {
        Course course = access.lock(id);
        applyCourse(course, input);
        return courseView(course);
    }

    @Transactional
    public void delete(long id) {
        Course course = access.lock(id);
        if (enrollments.existsByCourseId(id) || reviews.existsByCourseId(id)
                || submissions.existsByAssignmentLessonModuleCourseId(id) || results.existsByQuizModuleCourseId(id)) {
            throw Records.conflict("A course with enrollment or learning history cannot be deleted");
        }
        courses.delete(course);
    }

    public ModuleDetail module(long id) {
        return moduleDetail(Records.require(modules, id, "Module"));
    }

    @Transactional
    public ModuleView addModule(long courseId, ModuleInput input) {
        Course course = access.lock(courseId);
        CourseModule module = new CourseModule();
        applyModule(module, input);
        course.addModule(module);
        return moduleView(modules.save(module));
    }

    @Transactional
    public ModuleView updateModule(long id, ModuleInput input) {
        CourseModule module = Records.require(modules, id, "Module");
        access.lock(module.getCourse().getId());
        applyModule(module, input);
        return moduleView(module);
    }

    @Transactional
    public void deleteModule(long id) {
        CourseModule module = Records.require(modules, id, "Module");
        Course course = access.lock(module.getCourse().getId());
        if (submissions.existsByAssignmentLessonModuleId(id) || results.existsByQuizModuleId(id)) {
            throw Records.conflict("A module with learning history cannot be deleted");
        }
        course.getModules().remove(module);
    }

    public LessonView lesson(long id) {
        return lessonView(Records.require(lessons, id, "Lesson"));
    }

    @Transactional
    public LessonView addLesson(long moduleId, LessonInput input) {
        CourseModule module = Records.require(modules, moduleId, "Module");
        access.lock(module.getCourse().getId());
        Lesson lesson = new Lesson();
        applyLesson(lesson, input);
        module.addLesson(lesson);
        return lessonView(lessons.save(lesson));
    }

    @Transactional
    public LessonView updateLesson(long id, LessonInput input) {
        Lesson lesson = Records.require(lessons, id, "Lesson");
        access.lock(lesson.getModule().getCourse().getId());
        applyLesson(lesson, input);
        return lessonView(lesson);
    }

    @Transactional
    public void deleteLesson(long id) {
        Lesson lesson = Records.require(lessons, id, "Lesson");
        CourseModule module = lesson.getModule();
        access.lock(module.getCourse().getId());
        if (submissions.existsByAssignmentLessonId(id)) {
            throw Records.conflict("A lesson with submissions cannot be deleted");
        }
        module.getLessons().remove(lesson);
    }

    private void applyCourse(Course course, CourseInput input) {
        course.setTitle(input.title().strip());
        course.setDescription(input.description());
        course.setCategory(Records.require(categories, input.categoryId(), "Category"));
        course.setTeacher(access.requireRole(input.teacherId(), Role.TEACHER));
        Set<Long> tagIds = input.tagIds() == null ? Set.of() : input.tagIds();
        List<Tag> selected = tags.findAllById(tagIds);
        if (selected.size() != tagIds.size()) {
            throw Records.invalid("Every tag ID must reference an existing tag");
        }
        course.getTags().clear();
        course.getTags().addAll(selected);
    }

    private static void applyModule(CourseModule module, ModuleInput input) {
        module.setTitle(input.title().strip());
        module.setDescription(input.description());
        module.setPosition(input.position());
    }

    private static void applyLesson(Lesson lesson, LessonInput input) {
        lesson.setTitle(input.title().strip());
        lesson.setContent(input.content());
        lesson.setVideoUrl(input.videoUrl());
        lesson.setPosition(input.position());
    }

    private static CourseView courseView(Course course) {
        List<NamedView> tagViews = course.getTags().stream().sorted(Comparator.comparing(Tag::getId))
                .map(CatalogService::tagView).toList();
        return new CourseView(course.getId(), course.getTitle(), course.getDescription(),
                course.getCategory().getId(), course.getTeacher().getId(), tagViews);
    }

    private static ModuleView moduleView(CourseModule module) {
        return new ModuleView(module.getId(), module.getCourse().getId(), module.getTitle(),
                module.getDescription(), module.getPosition());
    }

    private static ModuleDetail moduleDetail(CourseModule module) {
        return new ModuleDetail(moduleView(module), module.getLessons().stream().map(CourseService::lessonView).toList());
    }

    private static LessonView lessonView(Lesson lesson) {
        return new LessonView(lesson.getId(), lesson.getModule().getId(), lesson.getTitle(),
                lesson.getContent(), lesson.getVideoUrl(), lesson.getPosition());
    }
}
