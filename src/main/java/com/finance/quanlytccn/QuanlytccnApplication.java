package com.finance.quanlytccn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class QuanlytccnApplication {

	public static void main(String[] args) {
		SpringApplication.run(QuanlytccnApplication.class, args);
	}

}
