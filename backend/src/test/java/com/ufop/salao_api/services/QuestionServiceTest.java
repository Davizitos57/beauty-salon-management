package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.repositories.ClientRepository;
import com.ufop.salao_api.repositories.QuestionRepository;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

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
    }

    @Test
    void deveCadastrarDuvidaDeNovoClienteComEmail() {
        simularCadastroDeCliente();
        simularCadastroDeDuvida();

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
        simularCadastroDeDuvida();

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

        simularCadastroDeDuvida();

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

        simularCadastroDeDuvida();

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

        simularCadastroDeDuvida();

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

    @Test
    void deveResponderDuvidaPendente() {
        Question question = criarDuvidaPendente();
        UUID id = question.getId();

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(question));

        when(questionRepository.save(question))
                .thenReturn(question);

        Question resultado = questionService.responder(
                id,
                "  Sim, atendemos aos sábados.  "
        );

        assertThat(resultado.getResposta())
                .isEqualTo("Sim, atendemos aos sábados.");

        assertThat(resultado.getStatus())
                .isEqualTo(QuestionStatus.ANSWERED);

        assertThat(resultado.getDataResposta())
                .isEqualTo(LocalDate.now());

        verify(questionRepository).findByIdForUpdate(id);
        verify(questionRepository).save(question);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void naoDeveAceitarRespostaVazia(String resposta) {
        Question question = criarDuvidaPendente();
        UUID id = question.getId();

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(question));

        assertThatThrownBy(() ->
                questionService.responder(id, resposta))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A resposta não pode estar vazia");

        assertThat(question.getStatus())
                .isEqualTo(QuestionStatus.PENDING);

        verify(questionRepository, never())
                .save(any(Question.class));
    }

    @Test
    void naoDeveAceitarRespostaAcimaDoLimite() {
        Question question = criarDuvidaPendente();
        UUID id = question.getId();

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(question));

        assertThatThrownBy(() ->
                questionService.responder(id, "a".repeat(256)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A resposta deve possuir até 255 caracteres");

        verify(questionRepository, never())
                .save(any(Question.class));
    }

    @Test
    void deveAceitarRespostaNoLimiteDeCaracteres() {
        Question question = criarDuvidaPendente();
        UUID id = question.getId();

        String resposta = "a".repeat(255);

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(question));

        when(questionRepository.save(question))
                .thenReturn(question);

        Question resultado = questionService.responder(id, resposta);

        assertThat(resultado.getResposta()).isEqualTo(resposta);

        assertThat(resultado.getStatus())
                .isEqualTo(QuestionStatus.ANSWERED);

        verify(questionRepository).save(question);
    }

    @Test
    void naoDeveResponderDuvidaJaRespondida() {
        Question question = criarDuvidaPendente();
        UUID id = question.getId();

        question.setResposta("Resposta original");
        question.setStatus(QuestionStatus.ANSWERED);
        question.setDataResposta(LocalDate.now());

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(question));

        assertThatThrownBy(() ->
                questionService.responder(id, "Nova resposta"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Esta pergunta já foi respondida");

        assertThat(question.getResposta())
                .isEqualTo("Resposta original");

        verify(questionRepository, never())
                .save(any(Question.class));
    }

    @Test
    void naoDeveResponderDuvidaInexistente() {
        UUID id = UUID.randomUUID();

        when(questionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                questionService.responder(id, "Resposta"))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Pergunta não encontrada");

        verify(questionRepository, never())
                .save(any(Question.class));
    }

    private void simularCadastroDeDuvida() {
        when(questionRepository.save(any(Question.class)))
                .thenAnswer(invocation -> {
                    Question question = invocation.getArgument(0);
                    question.setId(UUID.randomUUID());
                    return question;
                });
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

    private Question criarDuvidaPendente() {
        Question question = new Question();

        question.setId(UUID.randomUUID());
        question.setClient(criarClienteExistente());
        question.setContactName("Maria Silva");
        question.setContactPhone("31999990000");
        question.setContactEmail("maria@example.com");
        question.setPergunta("Vocês atendem aos sábados?");
        question.setStatus(QuestionStatus.PENDING);
        question.setDataEnvio(LocalDate.now());

        return question;
    }
}
