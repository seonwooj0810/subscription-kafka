package com.subscription.contract.infrastructure.client;

import java.util.UUID;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

import com.subscription.contract.domain.OutboxEvent;

public interface PaymentClient {

	@PostExchange("/internal/payments")
	void createPayment(@RequestBody CreatePaymentRequest request);

	record CreatePaymentRequest(UUID contractId, UUID memberId, String phoneNumber, Long amount) {

		public static CreatePaymentRequest from(OutboxEvent event) {
			return new CreatePaymentRequest(
				event.getContractId(),
				event.getMemberId(),
				event.getPhoneNumber(),
				event.getAmount()
			);
		}
	}
}
