package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionNotificationStatus;
import com.ufop.salao_api.entities.enums.StatusEmail;
import com.ufop.salao_api.services.templates.QuestionEmailTemplate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class QuestionNotificationServiceTest {

    private EmailService emailService;
    private QuestionEmailTemplate emailTemplate;
    private QuestionNotificationService notificationService;

    @BeforeEach
    void configurar() {
        emailService = mock(EmailService.class);
        emailTemplate = mock(QuestionEmailTemplate.class);

        notificationService = new QuestionNotificationService(
                emailService,
                emailTemplate
        );
    }

    @Test
    void deveEnviarRespostaPorEmail() {
        Question question = criarDuvida("maria@example.com");

        when(emailTemplate.answeredText(question))
                .thenReturn("Resposta em texto");

        when(emailTemplate.answeredHtml(question))
                .thenReturn("<p>Resposta em HTML</p>");

        when(emailService.sendEmail(any(Email.class)))
                .thenAnswer(invocation -> {
                    Email email = invocation.getArgument(0);
                    email.setStatusEmail(StatusEmail.SENT);
                    return email;
                });

        QuestionNotificationStatus status =
                notificationService.sendAnswer(question);

        assertThat(status)
                .isEqualTo(QuestionNotificationStatus.SENT);

        ArgumentCaptor<Email> captor =
                ArgumentCaptor.forClass(Email.class);

        verify(emailService).sendEmail(captor.capture());

        Email email = captor.getValue();

        assertThat(email.getEmailTo())
                .isEqualTo("maria@example.com");

        assertThat(email.getSubject())
                .isEqualTo("Sua dúvida foi respondida - Salão da Elisete");

        assertThat(email.getText())
                .isEqualTo("Resposta em texto");

        assertThat(email.getHtml())
                .isEqualTo("<p>Resposta em HTML</p>");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void naoDeveEnviarQuandoNaoPossuiEmail(String email) {
        Question question = criarDuvida(email);

        QuestionNotificationStatus status =
                notificationService.sendAnswer(question);

        assertThat(status)
                .isEqualTo(QuestionNotificationStatus.NO_EMAIL);

        verifyNoInteractions(emailService, emailTemplate);
    }

    @Test
    void deveRetornarErroQuandoEnvioFalhar() {
        Question question = criarDuvida("maria@example.com");

        when(emailTemplate.answeredText(question))
                .thenReturn("Resposta em texto");

        when(emailTemplate.answeredHtml(question))
                .thenReturn("<p>Resposta em HTML</p>");

        when(emailService.sendEmail(any(Email.class)))
                .thenAnswer(invocation -> {
                    Email email = invocation.getArgument(0);
                    email.setStatusEmail(StatusEmail.ERROR);
                    return email;
                });

        QuestionNotificationStatus status =
                notificationService.sendAnswer(question);

        assertThat(status)
                .isEqualTo(QuestionNotificationStatus.ERROR);

        verify(emailService).sendEmail(any(Email.class));
    }

    private Question criarDuvida(String email) {
        Question question = new Question();

        question.setId(UUID.randomUUID());
        question.setContactName("Maria Silva");
        question.setContactPhone("31999990000");
        question.setContactEmail(email);
        question.setPergunta("Vocês atendem aos sábados?");
        question.setResposta("Sim, mediante agendamento.");

        return question;
    }
}