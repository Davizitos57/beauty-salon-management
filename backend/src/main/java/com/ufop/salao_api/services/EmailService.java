package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.entities.enums.StatusEmail;
import com.ufop.salao_api.repositories.EmailRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

@Service
public class EmailService {

    @Autowired
    private EmailRepository emailRepository;
    @Autowired
    private JavaMailSender emailSender;

    @Value(value = "${spring.mail.username}")
    private String emailFrom;
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public Email sendEmail(Email email) {
        try {
            email.setSendEmailDate(LocalDateTime.now());
            email.setEmailFrom(emailFrom);

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(emailFrom);
            message.setTo(email.getEmailTo());
            message.setSubject(email.getSubject());
            message.setText(email.getText());

            emailSender.send(message);

            email.setStatusEmail(StatusEmail.SENT);

            log.info(
                "E-mail enviado com sucesso para {}",
                email.getEmailTo()
            );

        } catch (MailException e) {
            email.setStatusEmail(StatusEmail.ERROR);

            log.error(
                "Falha ao enviar e-mail para {}",
                email.getEmailTo(),
                e
            );
        }

        return emailRepository.save(email);
    }
}
