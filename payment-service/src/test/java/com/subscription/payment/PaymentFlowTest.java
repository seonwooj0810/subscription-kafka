package com.subscription.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.subscription.payment.application.OutboxPoller;
import com.subscription.payment.application.PaymentService;
import com.subscription.payment.domain.Payment;
import com.subscription.payment.domain.PaymentStatus;
import com.subscription.payment.infrastructure.OutboxEventRepository;
import com.subscription.payment.infrastructure.PaymentRepository;
import com.subscription.payment.presentation.dto.in.ContractCreatedMessage;
import com.subscription.payment.presentation.dto.in.MemberPhoneChangedMessage;

// 폴러가 끼어들지 않게 주기를 길게 두고, 필요할 때 직접 부른다
@SpringBootTest(properties = "outbox.poll-interval=1h")
@Testcontainers
class PaymentFlowTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@Container
	@ServiceConnection
	static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.2");

	@Autowired
	PaymentService paymentService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	PaymentRepository paymentRepository;
	@Autowired
	KafkaTemplate<String, Object> kafkaTemplate;
	@Autowired
	OutboxEventRepository outboxEventRepository;
	@Autowired
	TransactionTemplate transactionTemplate;

	private final UUID contractId = UUID.randomUUID();
	private final UUID memberId = UUID.randomUUID();

	@Test
	void 결제를_완료하면_계약_ID를_키로_Kafka에_보낸다() {
		createPayment();

		paymentService.completePayment(contractId);
		outboxPoller.sendPending();

		assertThat(receive("payment-completed", contractId)).isEqualTo("{\"contractId\":\"%s\"}".formatted(contractId));
	}

	@Test
	void 결제가_실패하면_계약_ID를_Kafka에_보낸다() {
		createPayment();

		paymentService.failPayment(contractId);
		outboxPoller.sendPending();

		assertThat(receive("payment-failed", contractId)).isEqualTo("{\"contractId\":\"%s\"}".formatted(contractId));
	}

	@Test
	void 한_폴러가_잡은_이벤트는_다른_폴러가_읽지_않는다() {
		createPayment();
		paymentService.completePayment(contractId);

		transactionTemplate.executeWithoutResult(status -> {
			assertThat(outboxEventRepository.lockPending()).isNotEmpty();
			assertThat(CompletableFuture.supplyAsync(this::lockPendingInOtherTransaction).join()).isZero();
		});
	}

	@Test
	void 이미_끝난_결제는_다시_완료할_수_없다() {
		createPayment();
		paymentService.completePayment(contractId);

		assertThatThrownBy(() -> paymentService.completePayment(contractId))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 같은_계약의_결제는_하나만_만든다() {
		assertThat(createPayment()).isEqualTo(createPayment());
	}

	@Test
	void 계약_생성_메시지를_받으면_결제를_만들고_탈퇴_메시지를_받으면_취소한다() {
		kafkaTemplate.send(
			"contract-created",
			Map.of("contractId", contractId, "memberId", memberId, "phoneNumber", "010-1111-1111", "amount", 10_000)
		);
		await().atMost(Duration.ofSeconds(20))
			.until(() -> paymentRepository.findByContractId(contractId).isPresent());

		kafkaTemplate.send("member-withdrawn", Map.of("memberId", memberId));
		await().atMost(Duration.ofSeconds(20))
			.untilAsserted(() -> assertThat(findPayment(contractId).getStatus()).isEqualTo(PaymentStatus.CANCELLED));
	}

	@Test
	void 회원이_탈퇴하면_결제_전인_건만_취소한다() {
		createPayment();
		UUID paidContractId = UUID.randomUUID();
		paymentService.createPayment(new ContractCreatedMessage(paidContractId, memberId, "010-1111-1111", 10_000L));
		paymentService.completePayment(paidContractId);

		paymentService.cancelPayments(memberId);

		assertThat(findPayment(contractId).getStatus()).isEqualTo(PaymentStatus.CANCELLED);
		assertThat(findPayment(paidContractId).getStatus()).isEqualTo(PaymentStatus.COMPLETED);
	}

	@Test
	void 회원_번호가_바뀌면_영수증_번호도_바뀐다() {
		createPayment();

		paymentService.changePhoneNumber(new MemberPhoneChangedMessage(memberId, "010-2222-2222"));

		assertThat(findPayment(contractId).getPayerPhoneNumber()).isEqualTo("010-2222-2222");
	}

	@Test
	void 번호_변경_메시지를_받으면_영수증_번호를_바꾼다() {
		createPayment();

		kafkaTemplate.send("member-phone-changed", Map.of("memberId", memberId, "phoneNumber", "010-3333-3333"));

		await().atMost(Duration.ofSeconds(20)).untilAsserted(
			() -> assertThat(findPayment(contractId).getPayerPhoneNumber()).isEqualTo("010-3333-3333")
		);
	}

	private String receive(String topic, UUID key) {
		Map<String, String> messages = new HashMap<>();
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(
			Map.of("bootstrap.servers", kafka.getBootstrapServers(), "group.id", "test", "auto.offset.reset", "earliest"),
			new StringDeserializer(),
			new StringDeserializer()
		)) {
			consumer.subscribe(List.of(topic));
			await().atMost(Duration.ofSeconds(20)).until(() -> {
				consumer.poll(Duration.ofMillis(200)).forEach(record -> messages.put(record.key(), record.value()));
				return messages.containsKey(key.toString());
			});
		}
		return messages.get(key.toString());
	}

	private Integer lockPendingInOtherTransaction() {
		return transactionTemplate.execute(status -> outboxEventRepository.lockPending().size());
	}

	private UUID createPayment() {
		return paymentService.createPayment(new ContractCreatedMessage(contractId, memberId, "010-1111-1111", 10_000L));
	}

	private Payment findPayment(UUID contractId) {
		return paymentRepository.findByContractId(contractId).orElseThrow();
	}
}
