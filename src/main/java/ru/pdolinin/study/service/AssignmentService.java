package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.Assignment;
import ru.pdolinin.study.entity.Course;
import ru.pdolinin.study.entity.Lesson;
import ru.pdolinin.study.entity.Role;
import ru.pdolinin.study.entity.Submission;
import ru.pdolinin.study.entity.User;
import ru.pdolinin.study.repository.AssignmentRepository;
import ru.pdolinin.study.repository.LessonRepository;
import ru.pdolinin.study.repository.SubmissionRepository;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {
    private final AssignmentRepository assignments;
    private final LessonRepository lessons;
    private final SubmissionRepository submissions;
    private final CourseAccess access;

    @Transactional
    public AssignmentView create(long lessonId, AssignmentInput input) {
        Lesson lesson = Records.require(lessons, lessonId, "Lesson");
        Course course = access.lock(lesson.getModule().getCourse().getId());
        access.requireTeacher(course, input.teacherId());
        Assignment assignment = new Assignment();
        apply(assignment, input);
        lesson.addAssignment(assignment);
        return assignmentView(assignments.save(assignment));
    }

    public AssignmentView assignment(long id) {
        return assignmentView(Records.require(assignments, id, "Assignment"));
    }

    public List<AssignmentView> byLesson(long lessonId) {
        Records.require(lessons, lessonId, "Lesson");
        return assignments.findAllByLessonIdOrderById(lessonId).stream().map(AssignmentService::assignmentView).toList();
    }

    @Transactional
    public AssignmentView update(long id, AssignmentInput input) {
        Assignment assignment = Records.require(assignments, id, "Assignment");
        Course course = lockCourse(assignment);
        access.requireTeacher(course, input.teacherId());
        if (assignment.getMaxScore() != input.maxScore() && submissions.existsByAssignmentId(id)) {
            throw Records.conflict("The maximum score is fixed once a student submits work");
        }
        apply(assignment, input);
        return assignmentView(assignment);
    }

    @Transactional
    public void delete(long id, long teacherId) {
        Assignment assignment = Records.require(assignments, id, "Assignment");
        access.requireTeacher(lockCourse(assignment), teacherId);
        if (submissions.existsByAssignmentId(id)) {
            throw Records.conflict("An assignment with submissions cannot be deleted");
        }
        assignment.getLesson().getAssignments().remove(assignment);
    }

    @Transactional
    public SubmissionView submit(long assignmentId, SubmissionInput input) {
        Assignment assignment = Records.require(assignments, assignmentId, "Assignment");
        User student = access.requireEnrolledStudent(lockCourse(assignment), input.studentId());
        if (submissions.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw Records.conflict("The student already submitted work for this assignment");
        }
        Instant submittedAt = Instant.now();
        if (submittedAt.isAfter(assignment.getDueAt())) {
            throw Records.conflict("The assignment deadline has passed");
        }
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setSubmittedAt(submittedAt);
        submission.setContent(input.content());
        return submissionView(submissions.save(submission));
    }

    @Transactional
    public SubmissionView grade(long submissionId, GradeInput input) {
        Submission submission = Records.require(submissions, submissionId, "Submission");
        Assignment assignment = submission.getAssignment();
        access.requireTeacher(lockCourse(assignment), input.teacherId());
        if (input.score() < 0 || input.score() > assignment.getMaxScore()) {
            throw Records.invalid("The score must be between zero and the assignment maximum");
        }
        submission.setScore(input.score());
        submission.setFeedback(input.feedback());
        return submissionView(submission);
    }

    public List<SubmissionView> byAssignment(long assignmentId, long teacherId) {
        Assignment assignment = Records.require(assignments, assignmentId, "Assignment");
        access.requireTeacher(assignment.getLesson().getModule().getCourse(), teacherId);
        return submissions.findAllByAssignmentIdOrderById(assignmentId).stream()
                .map(AssignmentService::submissionView).toList();
    }

    public List<SubmissionView> byStudent(long studentId) {
        access.requireRole(studentId, Role.STUDENT);
        return submissions.findAllByStudentIdOrderById(studentId).stream().map(AssignmentService::submissionView).toList();
    }

    private Course lockCourse(Assignment assignment) {
        return access.lock(assignment.getLesson().getModule().getCourse().getId());
    }

    private static void apply(Assignment assignment, AssignmentInput input) {
        assignment.setTitle(input.title().strip());
        assignment.setDescription(input.description());
        assignment.setDueAt(input.dueAt());
        assignment.setMaxScore(input.maxScore());
    }

    private static AssignmentView assignmentView(Assignment assignment) {
        return new AssignmentView(assignment.getId(), assignment.getLesson().getId(), assignment.getTitle(),
                assignment.getDescription(), assignment.getDueAt(), assignment.getMaxScore());
    }

    private static SubmissionView submissionView(Submission submission) {
        return new SubmissionView(submission.getId(), submission.getAssignment().getId(), submission.getStudent().getId(),
                submission.getSubmittedAt(), submission.getContent(), submission.getScore(), submission.getFeedback());
    }
}
