package com.novel.assistant.repository;

import com.novel.assistant.entity.WorldView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorldViewRepository extends JpaRepository<WorldView, Long> {
    List<WorldView> findByTypeOrderByIdAsc(String type);
    List<WorldView> findAllByOrderByIdAsc();
}
