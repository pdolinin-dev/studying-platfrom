package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Question;


public interface QuestionRepository extends JpaRepository<Question, Long> {
}
