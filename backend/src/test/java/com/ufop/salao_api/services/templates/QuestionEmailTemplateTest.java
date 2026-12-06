package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Question;

import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionEmailTemplateTest {

    private static final Path PREVIEW_DIR =
            Path.of("build", "email-preview");

    private final QuestionEmailTemplate template =
            new QuestionEmailTemplate(engine());

    private static SpringTemplateEngine engine() {
        ClassLoaderTemplateResolver resolver =
                new ClassLoaderTemplateResolver();

        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        return engine;
    }

    @Test
    void respostaHtmlContemDadosDaDuvida() throws IOException {
        Question question = criarDuvida();

        String html = template.answeredHtml(question);

        save("question-answered.html", html);

        assertThat(html)
                .contains("Dúvida respondida")
                .contains("Maria")
                .contains("Vocês atendem aos sábados?")
                .contains("Sim, mediante agendamento.")
                .contains("Sua dúvida")
                .contains("Nossa resposta")
                .contains("Elisete")
                .contains("cid:logo")
                .doesNotContainPattern("\\sth:[a-z]+=");
    }

    @Test
    void respostaEmTextoPuroContemDadosDaDuvida() {
        Question question = criarDuvida();

        String text = template.answeredText(question);

        assertThat(text)
                .contains("Olá, Maria!")
                .contains("Vocês atendem aos sábados?")
                .contains("Sim, mediante agendamento.")
                .contains("Equipe Salão da Elisete");
    }

    @Test
    void conteudoHtmlDeveSerEscapado() {
        Question question = criarDuvida();

        question.setContactName("<script>alert(1)</script>");
        question.setPergunta("<script>alert(2)</script>");
        question.setResposta("<script>alert(3)</script>");

        String html = template.answeredHtml(question);

        assertThat(html)
                .doesNotContain("<script>")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .contains("&lt;script&gt;alert(2)&lt;/script&gt;")
                .contains("&lt;script&gt;alert(3)&lt;/script&gt;");
    }

    @Test
    void deveUtilizarSomentePrimeiroNome() {
        Question question = criarDuvida();

        question.setContactName("Maria Oliveira Silva");

        assertThat(template.answeredHtml(question))
                .contains("Maria")
                .doesNotContain("Maria Oliveira Silva");

        assertThat(template.answeredText(question))
                .contains("Olá, Maria!")
                .doesNotContain("Maria Oliveira Silva");
    }

    private Question criarDuvida() {
        Question question = new Question();

        question.setContactName("Maria Silva");
        question.setContactEmail("maria@example.com");
        question.setContactPhone("31999990000");
        question.setPergunta("Vocês atendem aos sábados?");
        question.setResposta("Sim, mediante agendamento.");

        return question;
    }

    private static void save(String name, String html)
            throws IOException {

        Files.createDirectories(PREVIEW_DIR);

        Files.writeString(
                PREVIEW_DIR.resolve(name),
                html.replace(
                        "cid:logo",
                        "../../src/main/resources/static/email/logo.png"
                ),
                StandardCharsets.UTF_8
        );
    }
}