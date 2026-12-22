package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.EnrollmentView;
import ru.pdolinin.study.dto.PlatformDtos.ReviewInput;
import ru.pdolinin.study.dto.PlatformDtos.ReviewView;
import ru.pdolinin.study.entity.*;
import ru.pdolinin.study.repository.CourseRepository;
import ru.pdolinin.study.repository.CourseReviewRepository;
import ru.pdolinin.study.repository.EnrollmentRepository;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final CourseReviewRepository reviews;
    private final CourseAccess access;

    @Transactional
    public EnrollmentView enroll(long courseId, long studentId) {
        Course course = access.lock(courseId);
        User student = access.requireRole(studentId, Role.STUDENT);
        if (enrollments.findByCourseIdAndStudentId(courseId, studentId).isPresent()) {
            throw Records.conflict("The student is already enrolled");
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudent(student);
        enrollment.setEnrolledAt(Instant.now());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return enrollmentView(enrollments.save(enrollment));
    }

    @Transactional
    public EnrollmentView update(long courseId, long studentId, EnrollmentStatus status) {
        access.lock(courseId);
        Enrollment enrollment = enrollment(courseId, studentId);
        enrollment.setStatus(status);
        return enrollmentView(enrollment);
    }

    @Transactional
    public void unenroll(long courseId, long studentId) {
        access.lock(courseId);
        enrollments.delete(enrollment(courseId, studentId));
    }

    public List<EnrollmentView> byCourse(long courseId) {
        Records.require(courses, courseId, "Course");
        return enrollments.findAllByCourseIdOrderById(courseId).stream()
                .map(EnrollmentService::enrollmentView).toList();
    }

    public List<EnrollmentView> byStudent(long studentId) {
        access.requireRole(studentId, Role.STUDENT);
        return enrollments.findAllByStudentIdOrderById(studentId).stream()
                .map(EnrollmentService::enrollmentView).toList();
    }

    @Transactional
    public ReviewView addReview(long courseId, ReviewInput input) {
        Course course = access.lock(courseId);
        User student = access.requireEnrolledStudent(course, input.studentId());
        if (reviews.existsByCourseIdAndStudentId(courseId, student.getId())) {
            throw Records.conflict("The student already reviewed this course");
        }
        CourseReview review = new CourseReview();
        review.setCourse(course);
        review.setStudent(student);
        review.setRating(input.rating());
        review.setComment(input.comment());
        review.setCreatedAt(Instant.now());
        return reviewView(reviews.save(review));
    }

    public List<ReviewView> reviews(long courseId) {
        Records.require(courses, courseId, "Course");
        return reviews.findAllByCourseIdOrderById(courseId).stream().map(EnrollmentService::reviewView).toList();
    }

    private Enrollment enrollment(long courseId, long studentId) {
        return enrollments.findByCourseIdAndStudentId(courseId, studentId)
                .orElseThrow(() -> new PlatformException(PlatformException.Kind.NOT_FOUND, "Enrollment was not found"));
    }

    private static EnrollmentView enrollmentView(Enrollment enrollment) {
        Course course = enrollment.getCourse();
        return new EnrollmentView(enrollment.getId(), CatalogService.userView(enrollment.getStudent()),
                course.getId(), course.getTitle(), enrollment.getEnrolledAt(), enrollment.getStatus());
    }

    private static ReviewView reviewView(CourseReview review) {
        return new ReviewView(review.getId(), review.getCourse().getId(), review.getStudent().getId(),
                review.getRating(), review.getComment(), review.getCreatedAt());
    }
}
