package com.subscription.payment.presentation;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.subscription.payment.application.PaymentService;
import com.subscription.payment.presentation.dto.in.ContractCreatedMessage;

import lombok.RequiredArgsConstructor;

/** 계약 서비스가 Kafka로 보낸 이벤트를 받는다. */
@Component
@RequiredArgsConstructor
public class ContractEventListener {

	private final PaymentService paymentService;

	@KafkaListener(
		topics = "contract-created",
		properties = "spring.json.value.default.type=com.subscription.payment.presentation.dto.in.ContractCreatedMessage"
	)
	public void createPayment(ContractCreatedMessage message) {
		paymentService.createPayment(message);
	}
}
