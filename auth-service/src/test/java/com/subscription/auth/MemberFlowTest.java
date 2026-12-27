package com.subscription.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.subscription.auth.application.EventSender;
import com.subscription.auth.application.MemberService;
import com.subscription.auth.application.OutboxPoller;
import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.domain.OutboxStatus;
import com.subscription.auth.infrastructure.OutboxEventRepository;
import com.subscription.auth.presentation.dto.in.CreateMemberRequest;
import com.subscription.auth.presentation.dto.in.UpdateMemberRequest;

// 폴러가 끼어들지 않게 주기를 길게 두고, 필요할 때 직접 부른다
@SpringBootTest(properties = "outbox.poll-interval=1h")
@Testcontainers
class MemberFlowTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@Container
	@ServiceConnection
	static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.2");

	@MockitoSpyBean
	EventSender eventSender;
	@Autowired
	MemberService memberService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	OutboxEventRepository outboxEventRepository;

	@Test
	void 번호를_바꾸면_회원_ID를_키로_Kafka에_보낸다() {
		UUID memberId = createMember();

		memberService.updateMember(memberId, new UpdateMemberRequest("010-2222-2222"));
		outboxPoller.sendPending();

		assertThat(receive("member-phone-changed", memberId))
			.isEqualTo(
				"{\"eventId\":\"%s\",\"memberId\":\"%s\",\"phoneNumber\":\"010-2222-2222\"}"
					.formatted(findEvent(memberId).getId(), memberId)
			);
		assertThat(findEvent(memberId).getStatus()).isEqualTo(OutboxStatus.PROCESSED);
	}

	@Test
	void 탈퇴하면_회원_ID를_Kafka에_보낸다() {
		UUID memberId = createMember();

		memberService.withdrawMember(memberId);
		outboxPoller.sendPending();

		assertThat(receive("member-withdrawn", memberId)).isEqualTo("{\"memberId\":\"%s\"}".formatted(memberId));
	}

	@Test
	void 탈퇴한_회원은_조회하거나_바꿀_수_없다() {
		UUID memberId = createMember();
		memberService.withdrawMember(memberId);

		assertThatThrownBy(() -> memberService.getActiveMember(memberId)).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> memberService.updateMember(memberId, new UpdateMemberRequest("010-2222-2222")))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 보내기에_5번_실패하면_포기한다() {
		UUID memberId = createMember();
		doThrow(new RuntimeException("연결 실패")).when(eventSender).send(any());
		memberService.updateMember(memberId, new UpdateMemberRequest("010-2222-2222"));

		for (int i = 0; i < 5; i++) {
			outboxPoller.sendPending();
		}

		assertThat(findEvent(memberId).getStatus()).isEqualTo(OutboxStatus.FAILED);
	}

	private String receive(String topic, UUID memberId) {
		Map<String, String> messages = new HashMap<>();
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(
			Map.of("bootstrap.servers", kafka.getBootstrapServers(), "group.id", "test", "auto.offset.reset", "earliest"),
			new StringDeserializer(),
			new StringDeserializer()
		)) {
			consumer.subscribe(List.of(topic));
			await().atMost(Duration.ofSeconds(20)).until(() -> {
				consumer.poll(Duration.ofMillis(200)).forEach(record -> messages.put(record.key(), record.value()));
				return messages.containsKey(memberId.toString());
			});
		}
		return messages.get(memberId.toString());
	}

	private UUID createMember() {
		return memberService.createMember(new CreateMemberRequest("홍길동", "010-1111-1111"));
	}

	private OutboxEvent findEvent(UUID memberId) {
		return outboxEventRepository.findAll().stream()
			.filter(event -> event.getMemberId().equals(memberId))
			.findFirst()
			.orElseThrow();
	}
}
