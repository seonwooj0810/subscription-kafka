package com.subscription.contract;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.service.registry.ImportHttpServices;

import com.subscription.contract.infrastructure.client.AuthClient;
import com.subscription.contract.infrastructure.client.PaymentClient;

@EnableScheduling
@ImportHttpServices(group = "auth", types = AuthClient.class)
@ImportHttpServices(group = "payment", types = PaymentClient.class)
@SpringBootApplication
public class ContractApplication {

	public static void main(String[] args) {
		SpringApplication.run(ContractApplication.class, args);
	}
}
