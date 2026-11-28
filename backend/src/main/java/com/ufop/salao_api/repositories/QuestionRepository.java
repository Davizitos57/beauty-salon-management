package com.ufop.salao_api.repositories;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;

public interface QuestionRepository extends JpaRepository<Question, UUID> {
    List<Question> findByStatusOrderByDataEnvioDesc(QuestionStatus status);

    long countByStatus(QuestionStatus status);
}
