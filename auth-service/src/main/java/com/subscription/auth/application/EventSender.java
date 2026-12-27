package com.subscription.auth.application;

import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.infrastructure.kafka.dto.out.MemberPhoneChangedMessage;
import com.subscription.auth.infrastructure.kafka.dto.out.MemberWithdrawnMessage;
import com.subscription.config.KafkaTopicConfig;

import lombok.RequiredArgsConstructor;

/** 회원 이벤트를 Kafka에 한 번만 보낸다. 누가 받는지는 모른다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private static final long SEND_TIMEOUT_SECONDS = 5;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case MEMBER_PHONE_CHANGED ->
				send(KafkaTopicConfig.MEMBER_PHONE_CHANGED, event, MemberPhoneChangedMessage.from(event));
			case MEMBER_WITHDRAWN ->
				send(KafkaTopicConfig.MEMBER_WITHDRAWN, event, new MemberWithdrawnMessage(event.getMemberId()));
		}
	}

	/** send()는 저장 결과를 기다리지 않는다. 기다려야 실패가 예외로 올라가 Outbox가 다시 보낸다. */
	private void send(String topic, OutboxEvent event, Object message) {
		kafkaTemplate.send(topic, event.getMemberId().toString(), message)
			.orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
			.join();
	}
}
