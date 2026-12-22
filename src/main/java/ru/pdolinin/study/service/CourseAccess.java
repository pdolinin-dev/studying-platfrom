package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.pdolinin.study.entity.Course;
import ru.pdolinin.study.entity.Role;
import ru.pdolinin.study.entity.User;
import ru.pdolinin.study.repository.CourseRepository;
import ru.pdolinin.study.repository.EnrollmentRepository;
import ru.pdolinin.study.repository.UserRepository;

@Component
@RequiredArgsConstructor
class CourseAccess {
    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;

    Course lock(long courseId) {
        return courses.lockById(courseId).orElseThrow(() -> Records.missing("Course", courseId));
    }

    User requireRole(long userId, Role role) {
        User user = Records.require(users, userId, "User");
        if (user.getRole() != role) {
            throw Records.invalid("The user must have the " + role + " role");
        }
        return user;
    }

    void requireTeacher(Course course, long teacherId) {
        requireRole(teacherId, Role.TEACHER);
        if (!course.getTeacher().getId().equals(teacherId)) {
            throw Records.forbidden("Only the course teacher can perform this operation");
        }
    }

    User requireEnrolledStudent(Course course, long studentId) {
        User student = requireRole(studentId, Role.STUDENT);
        if (enrollments.findByCourseIdAndStudentId(course.getId(), studentId).isEmpty()) {
            throw Records.forbidden("The student must enroll in the course first");
        }
        return student;
    }
}
