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
import com.ufop.salao_api.repositories.QuestionRepository;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;

    private final ClientService clientService;

    public QuestionService(QuestionRepository questionRepository, ClientService clientService) {
        this.questionRepository = questionRepository;
        this.clientService = clientService;
    }

    @Transactional
    public Question criar(String name, String cellphoneNumber, String email, String pergunta) {
        if (pergunta == null || pergunta.isBlank()) {
            throw new IllegalArgumentException("A dúvida não pode estar vazia");
        }

        Client clientData = new Client();

        clientData.setName(name);
        clientData.setCellphoneNumber(cellphoneNumber);
        clientData.setEmail(email);

        Client client = clientService.findOrCreateClient(clientData);
        String normalizedPhone = cellphoneNumber.replaceAll("\\D", "");
        Question question = new Question(client, pergunta, name, normalizedPhone, email);

        return questionRepository.save(question);
    }

    @Transactional
    public Question responder(UUID questionId, String resposta) {
        Question question = questionRepository.findByIdForUpdate(questionId).orElseThrow(() -> new RecursoNaoEncontradoException("Pergunta não encontrada"));

        if (resposta == null || resposta.isBlank()) {
            throw new IllegalArgumentException("A resposta não pode estar vazia");
        }
        resposta = resposta.strip();

        if (resposta.length() > 255) {
            throw new IllegalArgumentException("A resposta deve possuir até 255 caracteres");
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
