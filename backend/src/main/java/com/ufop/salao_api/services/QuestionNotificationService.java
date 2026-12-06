package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionNotificationStatus;
import com.ufop.salao_api.entities.enums.StatusEmail;
import com.ufop.salao_api.services.templates.QuestionEmailTemplate;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class QuestionNotificationService {

    private final EmailService emailService;
    private final QuestionEmailTemplate emailTemplate;

    public QuestionNotificationService(EmailService emailService, QuestionEmailTemplate emailTemplate) {
        this.emailService = emailService;
        this.emailTemplate = emailTemplate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QuestionNotificationStatus sendAnswer(Question question) {

        String recipient = question.getContactEmail();

        if (recipient == null || recipient.isBlank()) {
            log.debug("Dúvida {} sem e-mail de contato.", question.getId());
            return QuestionNotificationStatus.NO_EMAIL;
        }

        Email email = new Email();

        email.setEmailTo(recipient);
        email.setSubject("Sua dúvida foi respondida - Salão da Elisete");
        email.setText(emailTemplate.answeredText(question));
        email.setHtml(emailTemplate.answeredHtml(question));

        Email result = emailService.sendEmail(email);

        if (result.getStatusEmail() == StatusEmail.SENT) {
            return QuestionNotificationStatus.SENT;
        }

        return QuestionNotificationStatus.ERROR;
    }
}