package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.CourseReview;

import java.util.List;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    boolean existsByCourseIdAndStudentId(long courseId, long studentId);

    boolean existsByCourseId(long courseId);

    List<CourseReview> findAllByCourseIdOrderById(long courseId);
}
