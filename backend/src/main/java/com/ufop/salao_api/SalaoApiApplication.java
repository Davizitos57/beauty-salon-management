package com.ufop.salao_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SalaoApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(SalaoApiApplication.class, args);
	}

}
