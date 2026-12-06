package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.services.EmailService;

import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Locale;

@Component
public class QuestionEmailTemplate {

    private static final Locale PT_BR =
            Locale.forLanguageTag("pt-BR");

    private final ITemplateEngine templateEngine;

    public QuestionEmailTemplate(ITemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public String answeredHtml(Question question) {
        Context context = new Context(PT_BR);

        context.setVariable("logoCid", "cid:" + EmailService.LOGO_CID);
        context.setVariable("clientName", firstName(question.getContactName()));
        context.setVariable("question", question.getPergunta());
        context.setVariable("answer", question.getResposta());

        return templateEngine.process("email/question-answered", context);
    }

    public String answeredText(Question question) {
        return """
                Olá, %s! Tudo bem?

                Recebemos sua dúvida e temos uma resposta para você.

                Sua dúvida:
                %s

                Nossa resposta:
                %s

                Agradecemos pelo contato e pela preferência!

                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                firstName(question.getContactName()),
                question.getPergunta(),
                question.getResposta()
        );
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }

        return fullName.trim().split("\\s+")[0];
    }
}