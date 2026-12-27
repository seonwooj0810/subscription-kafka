package com.subscription.payment.application;

import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.subscription.config.KafkaTopicConfig;
import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.infrastructure.client.ContractClient;
import com.subscription.payment.infrastructure.kafka.dto.out.PaymentCompletedMessage;

import lombok.RequiredArgsConstructor;

/** 결제 완료는 Kafka로 보내고, 결제 실패는 아직 계약 서비스를 직접 부른다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private static final long SEND_TIMEOUT_SECONDS = 5;

	private final ContractClient contractClient;
	private final KafkaTemplate<String, Object> kafkaTemplate;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case PAYMENT_COMPLETED -> sendPaymentCompleted(event);
			case PAYMENT_FAILED -> contractClient.cancelContract(event.getContractId());
		}
	}

	/** send()는 저장 결과를 기다리지 않는다. 기다려야 실패가 예외로 올라가 Outbox가 다시 보낸다. */
	private void sendPaymentCompleted(OutboxEvent event) {
		kafkaTemplate.send(
			KafkaTopicConfig.PAYMENT_COMPLETED,
			event.getContractId().toString(),
			new PaymentCompletedMessage(event.getContractId())
		).orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS).join();
	}
}
