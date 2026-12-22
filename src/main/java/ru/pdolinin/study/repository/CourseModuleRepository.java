package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.CourseModule;


public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
}
