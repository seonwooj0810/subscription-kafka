package com.subscription.contract.presentation;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.subscription.contract.application.ContractService;
import com.subscription.contract.presentation.dto.in.PaymentCompletedMessage;
import com.subscription.contract.presentation.dto.in.PaymentFailedMessage;

import lombok.RequiredArgsConstructor;

/** 결제 서비스가 Kafka로 보낸 이벤트를 받는다. */
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

	private final ContractService contractService;

	@KafkaListener(
		topics = "payment-completed",
		properties = "spring.json.value.default.type=com.subscription.contract.presentation.dto.in.PaymentCompletedMessage"
	)
	public void activateContract(PaymentCompletedMessage message) {
		contractService.activateContract(message.contractId());
	}

	@KafkaListener(
		topics = "payment-failed",
		properties = "spring.json.value.default.type=com.subscription.contract.presentation.dto.in.PaymentFailedMessage"
	)
	public void cancelContract(PaymentFailedMessage message) {
		contractService.cancelContract(message.contractId());
	}
}
