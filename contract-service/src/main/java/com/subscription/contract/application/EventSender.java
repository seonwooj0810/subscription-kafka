package com.subscription.contract.application;

import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.subscription.config.KafkaTopicConfig;
import com.subscription.contract.domain.OutboxEvent;
import com.subscription.contract.infrastructure.kafka.dto.out.ContractCreatedMessage;

import lombok.RequiredArgsConstructor;

/** 계약 이벤트를 Kafka에 보낸다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private static final long SEND_TIMEOUT_SECONDS = 5;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case CONTRACT_CREATED -> send(KafkaTopicConfig.CONTRACT_CREATED, event, ContractCreatedMessage.from(event));
		}
	}

	/** send()는 저장 결과를 기다리지 않는다. 기다려야 실패가 예외로 올라가 Outbox가 다시 보낸다. */
	private void send(String topic, OutboxEvent event, Object message) {
		kafkaTemplate.send(topic, event.getContractId().toString(), message)
			.orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
			.join();
	}
}
