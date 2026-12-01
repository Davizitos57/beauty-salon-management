package com.ufop.salao_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:salao_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",

        "spring.mail.username=teste@salao.local",
        "spring.mail.password=teste",

        "ADMIN_USERNAME=elisete",
        "ADMIN_PASSWORD=senha-administrativa-de-teste-1234",

        "app.security.appointment-token-secret=chave-de-teste-com-mais-de-32-caracteres"
})
class SalaoApiApplicationTests {

    @MockitoBean
    private JavaMailSender emailSender;

    @Test
    void contextLoads() {
    }
}
