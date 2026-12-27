package com.subscription.payment.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import com.subscription.payment.domain.EventType;
import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.domain.Payment;
import com.subscription.payment.infrastructure.client.ContractClient;

class EventSenderTest {

	@SuppressWarnings("unchecked")
	private final KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
	private final EventSender eventSender = new EventSender(mock(ContractClient.class), kafkaTemplate);

	@Test
	void Kafka가_저장하지_못하면_예외를_던져_다시_보내게_한다() {
		when(kafkaTemplate.send(anyString(), anyString(), any()))
			.thenReturn(CompletableFuture.failedFuture(new IllegalStateException("저장 실패")));
		Payment payment = Payment.create(UUID.randomUUID(), UUID.randomUUID(), "010-1111-1111", 10_000L);

		assertThatThrownBy(() -> eventSender.send(OutboxEvent.from(EventType.PAYMENT_COMPLETED, payment)))
			.hasRootCauseMessage("저장 실패");
	}
}
