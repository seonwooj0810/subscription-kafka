package com.subscription.payment.application;

import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.subscription.config.KafkaTopicConfig;
import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.infrastructure.kafka.dto.out.PaymentCompletedMessage;
import com.subscription.payment.infrastructure.kafka.dto.out.PaymentFailedMessage;

import lombok.RequiredArgsConstructor;

/** 결제 이벤트를 Kafka에 보낸다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private static final long SEND_TIMEOUT_SECONDS = 5;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case PAYMENT_COMPLETED ->
				send(KafkaTopicConfig.PAYMENT_COMPLETED, event, new PaymentCompletedMessage(event.getContractId()));
			case PAYMENT_FAILED ->
				send(KafkaTopicConfig.PAYMENT_FAILED, event, new PaymentFailedMessage(event.getContractId()));
		}
	}

	/** send()는 저장 결과를 기다리지 않는다. 기다려야 실패가 예외로 올라가 Outbox가 다시 보낸다. */
	private void send(String topic, OutboxEvent event, Object message) {
		kafkaTemplate.send(topic, event.getContractId().toString(), message)
			.orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
			.join();
	}
}
