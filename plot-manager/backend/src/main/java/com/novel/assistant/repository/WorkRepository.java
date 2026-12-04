package com.novel.assistant.repository;

import com.novel.assistant.entity.Work;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkRepository extends JpaRepository<Work, Long> {
    List<Work> findAllByOrderByUpdatedAtDescIdAsc();
}
