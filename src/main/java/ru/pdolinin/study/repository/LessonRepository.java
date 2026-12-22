package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Lesson;


public interface LessonRepository extends JpaRepository<Lesson, Long> {
}
