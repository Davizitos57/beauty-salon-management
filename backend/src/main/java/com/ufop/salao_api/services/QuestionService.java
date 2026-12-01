package com.ufop.salao_api.services;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.ClientRepository;
import com.ufop.salao_api.repositories.QuestionRepository;

@Service 
public class QuestionService {
    
    private final QuestionRepository questionRepository;

    private final ClientRepository clientRepository;

    public QuestionService(QuestionRepository questionRepository, ClientRepository clientRepository) {
        this.questionRepository = questionRepository;
        this.clientRepository = clientRepository;
    }

    @Transactional
    public Question criar(UUID clientId, String pergunta) {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado"));

        if (pergunta == null || pergunta.isBlank()) {
            throw new IllegalArgumentException("A pergunta não pode estar vazia");
        }

        Question question = new Question(client, pergunta);

        return questionRepository.save(question);
    }

    @Transactional
    public Question responder(UUID questionId, String resposta) {
        Question question = questionRepository.findById(questionId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Pergunta não encontrada"));

        if (resposta == null || resposta.isBlank()) {
            throw new IllegalArgumentException("A resposta não pode estar vazia");
        }

        if (question.getStatus() == QuestionStatus.ANSWERED) {
            throw new IllegalArgumentException("Esta pergunta já foi respondida");
        }

        question.setResposta(resposta);
        question.setStatus(QuestionStatus.ANSWERED);
        question.setDataResposta(LocalDate.now());

        return questionRepository.save(question);
    }

    @Transactional(readOnly = true)
    public List<Question> buscarTodas() {
        return questionRepository.findAll();
    }   

    @Transactional(readOnly = true)
    public Question buscarPorID(UUID id){
        return questionRepository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma dúvida encontrada com o ID:" + id));
    }   

    @Transactional(readOnly = true)
    public List<Question> buscarPorStatus(QuestionStatus status){
        return questionRepository.findByStatusOrderByDataEnvioDesc(status);
    } 
}
