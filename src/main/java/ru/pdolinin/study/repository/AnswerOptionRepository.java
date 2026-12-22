package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.AnswerOption;


public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {
}
