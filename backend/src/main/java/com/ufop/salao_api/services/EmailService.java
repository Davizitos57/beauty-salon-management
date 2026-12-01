package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.entities.enums.StatusEmail;
import com.ufop.salao_api.repositories.EmailRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

@Slf4j
@Service
public class EmailService {

    /** Content-ID usado nos templates: {@code <img src="cid:logo">}. */
    public static final String LOGO_CID = "logo";
    private static final ClassPathResource LOGO = new ClassPathResource("static/email/logo.png");

    private final EmailRepository emailRepository;
    private final JavaMailSender emailSender;

    public EmailService(EmailRepository emailRepository, JavaMailSender emailSender) {
        this.emailRepository = emailRepository;
        this.emailSender = emailSender;
    }

    @Value(value = "${spring.mail.username}")
    private String emailFrom;
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    /**
     * Envia o e-mail e registra o resultado. Quando {@link Email#getHtml()} está
     * preenchido, envia multipart (texto puro + HTML) com o logo embutido.
     */
    public Email sendEmail(Email email) {
        try {
            email.setSendEmailDate(LocalDateTime.now());
            email.setEmailFrom(emailFrom);

            MimeMessage message = emailSender.createMimeMessage();
            boolean hasHtml = email.getHtml() != null && !email.getHtml().isBlank();
            MimeMessageHelper helper = new MimeMessageHelper(message, hasHtml, StandardCharsets.UTF_8.name());

            helper.setFrom(emailFrom);
            helper.setTo(email.getEmailTo());
            helper.setSubject(email.getSubject());

            if (hasHtml) {
                helper.setText(email.getText(), email.getHtml());
                if (LOGO.exists()) {
                    helper.addInline(LOGO_CID, LOGO, "image/png");
                }
            } else {
                helper.setText(email.getText());
            }

            emailSender.send(message);
            email.setStatusEmail(StatusEmail.SENT);
            log.info(
                    "E-mail enviado com sucesso para {}",
                    email.getEmailTo()
            );
        } catch (MailException | MessagingException e) {
            log.error("Falha ao enviar e-mail para {}: {}", email.getEmailTo(), e.getMessage());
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
