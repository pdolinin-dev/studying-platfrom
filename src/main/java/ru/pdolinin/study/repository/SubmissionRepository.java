package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Submission;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignmentIdAndStudentId(long assignmentId, long studentId);

    boolean existsByAssignmentLessonModuleCourseId(long courseId);

    boolean existsByAssignmentId(long assignmentId);

    boolean existsByAssignmentLessonId(long lessonId);

    boolean existsByAssignmentLessonModuleId(long moduleId);

    List<Submission> findAllByAssignmentIdOrderById(long assignmentId);

    List<Submission> findAllByStudentIdOrderById(long studentId);
}
