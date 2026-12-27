package com.subscription.contract.infrastructure.client;

import java.util.UUID;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

import com.subscription.contract.infrastructure.client.dto.out.CreatePaymentRequest;

public interface PaymentClient {

	@PostExchange("/internal/payments")
	void createPayment(@RequestBody CreatePaymentRequest request);
}
