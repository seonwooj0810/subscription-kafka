package com.subscription.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.service.registry.ImportHttpServices;

import com.subscription.auth.infrastructure.client.ContractClient;
import com.subscription.auth.infrastructure.client.PaymentClient;

@EnableScheduling
@ImportHttpServices(group = "contract", types = ContractClient.class)
@ImportHttpServices(group = "payment", types = PaymentClient.class)
@SpringBootApplication
public class AuthApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuthApplication.class, args);
	}
}
