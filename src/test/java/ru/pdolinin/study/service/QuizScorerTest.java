package ru.pdolinin.study.service;

import org.junit.jupiter.api.Test;
import ru.pdolinin.study.entity.AnswerOption;
import ru.pdolinin.study.entity.Question;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuizScorerTest {
    @Test
    void countsOnlyCorrectAnswers() {
        Question first = question(1, option(10, true));
        Question second = question(2, option(20, false));
        assertThat(QuizScorer.score(List.of(first, second), Map.of(1L, 10L, 2L, 20L))).isEqualTo(1);
    }

    @Test
    void unansweredQuestionsGiveZeroPoints() {
        assertThat(QuizScorer.score(List.of(question(1, option(10, true))), Map.of())).isZero();
    }

    @Test
    void rejectsQuestionsFromAnotherQuiz() {
        assertThatThrownBy(() -> QuizScorer.score(List.of(question(1, option(10, true))), Map.of(2L, 10L)))
                .hasMessageContaining("belong to this quiz");
    }

    @Test
    void rejectsOptionsFromAnotherQuestion() {
        Question first = question(1, option(10, true));
        Question second = question(2, option(20, true));
        assertThatThrownBy(() -> QuizScorer.score(List.of(first, second), Map.of(1L, 20L)))
                .hasMessageContaining("belong to its question");
    }

    private static Question question(long id, AnswerOption option) {
        Question question = mock(Question.class);
        when(question.getId()).thenReturn(id);
        when(question.getOptions()).thenReturn(List.of(option));
        return question;
    }

    private static AnswerOption option(long id, boolean correct) {
        AnswerOption option = mock(AnswerOption.class);
        when(option.getId()).thenReturn(id);
        when(option.isCorrect()).thenReturn(correct);
        return option;
    }
}
