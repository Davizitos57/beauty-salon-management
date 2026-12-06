package com.ufop.salao_api.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;

public interface QuestionRepository extends JpaRepository<Question, UUID> {
    List<Question> findByStatusOrderByDataEnvioDesc(QuestionStatus status);
    long countByStatus(QuestionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Question q WHERE q.id = :id")
    Optional<Question> findByIdForUpdate(@Param("id") UUID id);
}