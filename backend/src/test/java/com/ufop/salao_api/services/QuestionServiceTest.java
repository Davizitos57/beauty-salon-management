
package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.repositories.ClientRepository;
import com.ufop.salao_api.repositories.QuestionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ClientRepository clientRepository;

    private QuestionService questionService;

    @BeforeEach
    void configurar() {
        ClientService clientService =
                new ClientService(clientRepository);

        questionService = new QuestionService(
                questionRepository,
                clientService
        );

        when(questionRepository.save(any(Question.class)))
                .thenAnswer(invocation -> {
                    Question question = invocation.getArgument(0);
                    question.setId(UUID.randomUUID());
                    return question;
                });
    }

    @Test
    void deveCadastrarDuvidaDeNovoClienteComEmail() {
        simularCadastroDeCliente();

        Question question = questionService.criar(
                "Maria Silva",
                "(31) 99999-0000",
                "maria@example.com",
                "Qual é a duração do alisamento?"
        );

        assertNotNull(question.getId());
        assertNotNull(question.getClient());

        assertEquals(
                QuestionStatus.PENDING,
                question.getStatus()
        );

        assertEquals("Maria Silva", question.getContactName());
        assertEquals("31999990000", question.getContactPhone());
        assertEquals("maria@example.com", question.getContactEmail());
        assertEquals(
                "Qual é a duração do alisamento?",
                question.getPergunta()
        );

        assertEquals(LocalDate.now(), question.getDataEnvio());
        assertNull(question.getResposta());
        assertNull(question.getDataResposta());

        verify(clientRepository).save(any(Client.class));
        verify(questionRepository).save(question);
    }

    @Test
    void deveCadastrarDuvidaDeNovoClienteSemEmail() {
        simularCadastroDeCliente();

        Question question = questionService.criar(
                "Ana Oliveira",
                "(31) 98888-0000",
                null,
                "Vocês atendem aos sábados?"
        );

        assertNotNull(question.getId());
        assertNull(question.getContactEmail());
        assertNull(question.getClient().getEmail());

        assertEquals(
                QuestionStatus.PENDING,
                question.getStatus()
        );

        verify(clientRepository).save(any(Client.class));
        verify(questionRepository).save(question);
    }

    @Test
    void deveReutilizarClienteExistentePeloTelefone() {
        Client cliente = criarClienteExistente();

        when(clientRepository.findByCellphoneNumber("31999990000"))
                .thenReturn(cliente);

        Question question = questionService.criar(
                "Maria Silva",
                "(31) 99999-0000",
                "maria@example.com",
                "Qual é o preço do corte?"
        );

        assertSame(cliente, question.getClient());

        verify(clientRepository, never())
                .save(any(Client.class));

        verify(questionRepository).save(question);
    }

    @Test
    void naoDeveSobrescreverDadosDeClienteExistente() {
        Client cliente = criarClienteExistente();

        when(clientRepository.findByCellphoneNumber("31999990000"))
                .thenReturn(cliente);

        Question question = questionService.criar(
                "Maria Souza",
                "(31) 99999-0000",
                "outro@example.com",
                "Vocês realizam hidratação?"
        );

        assertEquals("Maria Silva", cliente.getName());
        assertEquals("maria@example.com", cliente.getEmail());

        assertEquals("Maria Souza", question.getContactName());
        assertEquals("outro@example.com", question.getContactEmail());

        verify(clientRepository, never())
                .save(any(Client.class));
    }

    @Test
    void naoDeveUtilizarEmailAnteriorQuandoNaoForInformado() {
        Client cliente = criarClienteExistente();

        when(clientRepository.findByCellphoneNumber("31999990000"))
                .thenReturn(cliente);

        Question question = questionService.criar(
                "Maria Silva",
                "(31) 99999-0000",
                null,
                "Qual é o horário de funcionamento?"
        );

        assertEquals("maria@example.com", cliente.getEmail());
        assertNull(question.getContactEmail());
        assertNotNull(question.getContactPhone());

        verify(clientRepository, never())
                .save(any(Client.class));
    }

    private void simularCadastroDeCliente() {
        when(clientRepository.save(any(Client.class)))
                .thenAnswer(invocation -> {
                    Client cliente = invocation.getArgument(0);
                    cliente.setId(UUID.randomUUID());
                    return cliente;
                });
    }

    private Client criarClienteExistente() {
        Client cliente = new Client();

        cliente.setId(UUID.randomUUID());
        cliente.setName("Maria Silva");
        cliente.setCellphoneNumber("31999990000");
        cliente.setEmail("maria@example.com");

        return cliente;
    }
}