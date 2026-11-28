package com.ufop.salao_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {"spring.mail.username=teste@salao.local"})
class SalaoApiApplicationTests {

    @MockitoBean
    private JavaMailSender emailSender;

    @Test
    void contextLoads() {
    }
}
