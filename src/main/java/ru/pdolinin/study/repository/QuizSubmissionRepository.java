package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.QuizSubmission;

import java.util.List;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    boolean existsByQuizModuleCourseId(long courseId);

    boolean existsByQuizModuleId(long moduleId);

    boolean existsByQuizId(long quizId);

    List<QuizSubmission> findAllByQuizIdOrderById(long quizId);

    List<QuizSubmission> findAllByStudentIdOrderById(long studentId);
}
