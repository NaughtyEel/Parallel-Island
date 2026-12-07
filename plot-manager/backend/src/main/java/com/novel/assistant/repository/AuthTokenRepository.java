package com.novel.assistant.repository;

import com.novel.assistant.entity.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
    Optional<AuthToken> findByToken(String token);
    List<AuthToken> findByUserIdOrderByIdDesc(Long userId);
    void deleteByToken(String token);
    void deleteByUserId(Long userId);
}
