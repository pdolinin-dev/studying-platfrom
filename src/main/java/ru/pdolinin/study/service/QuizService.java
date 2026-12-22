package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.*;
import ru.pdolinin.study.repository.CourseModuleRepository;
import ru.pdolinin.study.repository.QuizRepository;
import ru.pdolinin.study.repository.QuizSubmissionRepository;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {
    private final QuizRepository quizzes;
    private final CourseModuleRepository modules;
    private final QuizSubmissionRepository results;
    private final CourseAccess access;

    @Transactional
    public QuizView create(long moduleId, QuizInput input) {
        CourseModule module = Records.require(modules, moduleId, "Module");
        access.requireTeacher(access.lock(module.getCourse().getId()), input.teacherId());
        if (module.getQuiz() != null) {
            throw Records.conflict("The module already has a quiz");
        }
        Quiz quiz = new Quiz();
        apply(quiz, input);
        module.attachQuiz(quiz);
        return quizView(quizzes.save(quiz));
    }

    public QuizView quiz(long id) {
        return quizView(Records.require(quizzes, id, "Quiz"));
    }

    public QuizView byModule(long moduleId) {
        Quiz quiz = Records.require(modules, moduleId, "Module").getQuiz();
        if (quiz == null) {
            throw Records.missing("Quiz for module", moduleId);
        }
        return quizView(quiz);
    }

    @Transactional
    public QuizView update(long id, QuizInput input) {
        Quiz quiz = Records.require(quizzes, id, "Quiz");
        access.requireTeacher(lockCourse(quiz), input.teacherId());
        requireNoResults(id);
        apply(quiz, input);
        return quizView(quizzes.saveAndFlush(quiz));
    }

    @Transactional
    public void delete(long id, long teacherId) {
        Quiz quiz = Records.require(quizzes, id, "Quiz");
        access.requireTeacher(lockCourse(quiz), teacherId);
        requireNoResults(id);
        quiz.getModule().removeQuiz();
    }

    @Transactional
    public QuizResult take(long id, QuizAttempt input) {
        Quiz quiz = Records.require(quizzes, id, "Quiz");
        User student = access.requireEnrolledStudent(lockCourse(quiz), input.studentId());
        int score = QuizScorer.score(quiz.getQuestions(), input.answers());
        QuizSubmission result = new QuizSubmission();
        result.setQuiz(quiz);
        result.setStudent(student);
        result.setScore(score);
        result.setMaxScore(quiz.getQuestions().size());
        result.setTakenAt(Instant.now());
        return resultView(results.save(result));
    }

    public List<QuizResult> byQuiz(long id, long teacherId) {
        Quiz quiz = Records.require(quizzes, id, "Quiz");
        access.requireTeacher(quiz.getModule().getCourse(), teacherId);
        return results.findAllByQuizIdOrderById(id).stream().map(QuizService::resultView).toList();
    }

    public List<QuizResult> byStudent(long studentId) {
        access.requireRole(studentId, Role.STUDENT);
        return results.findAllByStudentIdOrderById(studentId).stream().map(QuizService::resultView).toList();
    }

    private Course lockCourse(Quiz quiz) {
        return access.lock(quiz.getModule().getCourse().getId());
    }

    private void requireNoResults(long id) {
        if (results.existsByQuizId(id)) {
            throw Records.conflict("A quiz with recorded attempts cannot be changed or deleted");
        }
    }

    private static void apply(Quiz quiz, QuizInput input) {
        quiz.setTitle(input.title().strip());
        quiz.getQuestions().clear();
        for (QuestionInput inputQuestion : input.questions()) {
            if (inputQuestion.options().stream().filter(OptionInput::correct).count() != 1) {
                throw Records.invalid("Every question must have exactly one correct option");
            }
            Question question = new Question();
            question.setText(inputQuestion.text());
            for (OptionInput inputOption : inputQuestion.options()) {
                AnswerOption option = new AnswerOption();
                option.setText(inputOption.text());
                option.setCorrect(inputOption.correct());
                question.addOption(option);
            }
            quiz.addQuestion(question);
        }
    }

    private static QuizView quizView(Quiz quiz) {
        List<QuestionView> questions = quiz.getQuestions().stream()
                .map(question -> new QuestionView(question.getId(), question.getText(), question.getOptions().stream()
                        .map(option -> new OptionView(option.getId(), option.getText())).toList()))
                .toList();
        return new QuizView(quiz.getId(), quiz.getModule().getId(), quiz.getTitle(), questions);
    }

    private static QuizResult resultView(QuizSubmission result) {
        return new QuizResult(result.getId(), result.getQuiz().getId(), result.getStudent().getId(),
                result.getScore(), result.getMaxScore(), result.getTakenAt());
    }
}
