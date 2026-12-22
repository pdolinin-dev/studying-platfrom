package ru.pdolinin.study.service;

import ru.pdolinin.study.entity.AnswerOption;
import ru.pdolinin.study.entity.Question;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class QuizScorer {
    private QuizScorer() {
    }

    static int score(List<Question> questions, Map<Long, Long> answers) {
        Map<Long, Question> byId = new HashMap<>();
        questions.forEach(question -> byId.put(question.getId(), question));

        int score = 0;
        for (Map.Entry<Long, Long> answer : answers.entrySet()) {
            Question question = byId.get(answer.getKey());
            if (question == null) {
                throw Records.invalid("Every answered question must belong to this quiz");
            }
            AnswerOption selected = question.getOptions().stream()
                    .filter(option -> option.getId().equals(answer.getValue()))
                    .findFirst().orElseThrow(() -> Records.invalid("The selected option must belong to its question"));
            if (selected.isCorrect()) {
                score++;
            }
        }
        return score;
    }
}
