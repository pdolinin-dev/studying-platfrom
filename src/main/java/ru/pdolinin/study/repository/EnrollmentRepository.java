package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Enrollment;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);

    List<Enrollment> findAllByCourseIdOrderById(long courseId);

    List<Enrollment> findAllByStudentIdOrderById(long studentId);

    boolean existsByCourseId(long courseId);
}
