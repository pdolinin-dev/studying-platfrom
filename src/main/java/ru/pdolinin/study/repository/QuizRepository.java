package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Quiz;


public interface QuizRepository extends JpaRepository<Quiz, Long> {
}
