package ru.pdolinin.study.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.pdolinin.study.entity.Tag;


public interface TagRepository extends JpaRepository<Tag, Long> {
}
