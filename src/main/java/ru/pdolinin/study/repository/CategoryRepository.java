package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Category;


public interface CategoryRepository extends JpaRepository<Category, Long> {
}
