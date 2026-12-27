package com.subscription.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.verify;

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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.subscription.payment.application.OutboxPoller;
import com.subscription.payment.application.PaymentService;
import com.subscription.payment.domain.Payment;
import com.subscription.payment.domain.PaymentStatus;
import com.subscription.payment.infrastructure.PaymentRepository;
import com.subscription.payment.infrastructure.client.ContractClient;
import com.subscription.payment.presentation.dto.in.ChangePhoneNumberRequest;
import com.subscription.payment.presentation.dto.in.CreatePaymentRequest;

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

	@MockitoBean
	ContractClient contractClient;
	@Autowired
	PaymentService paymentService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	PaymentRepository paymentRepository;

	private final UUID contractId = UUID.randomUUID();
	private final UUID memberId = UUID.randomUUID();

	@Test
	void 결제를_완료하면_계약_ID를_키로_Kafka에_보낸다() {
		createPayment();

		paymentService.completePayment(contractId);
		outboxPoller.sendPending();

		Map<String, String> messages = new HashMap<>();
		try (KafkaConsumer<String, String> consumer = createConsumer()) {
			consumer.subscribe(List.of("payment-completed"));
			await().atMost(Duration.ofSeconds(20)).until(() -> {
				consumer.poll(Duration.ofMillis(200)).forEach(record -> messages.put(record.key(), record.value()));
				return messages.containsKey(contractId.toString());
			});
		}
		assertThat(messages.get(contractId.toString())).isEqualTo("{\"contractId\":\"%s\"}".formatted(contractId));
	}

	@Test
	void 결제가_실패하면_계약을_취소하라고_알린다() {
		createPayment();

		paymentService.failPayment(contractId);
		outboxPoller.sendPending();

		verify(contractClient).cancelContract(contractId);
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
	void 회원이_탈퇴하면_결제_전인_건만_취소한다() {
		createPayment();
		UUID paidContractId = UUID.randomUUID();
		paymentService.createPayment(new CreatePaymentRequest(paidContractId, memberId, "010-1111-1111", 10_000L));
		paymentService.completePayment(paidContractId);

		paymentService.cancelPayments(memberId);

		assertThat(findPayment(contractId).getStatus()).isEqualTo(PaymentStatus.CANCELLED);
		assertThat(findPayment(paidContractId).getStatus()).isEqualTo(PaymentStatus.COMPLETED);
	}

	@Test
	void 회원_번호가_바뀌면_영수증_번호도_바뀐다() {
		createPayment();

		paymentService.changePhoneNumber(memberId, new ChangePhoneNumberRequest("010-2222-2222"));

		assertThat(findPayment(contractId).getPayerPhoneNumber()).isEqualTo("010-2222-2222");
	}

	private KafkaConsumer<String, String> createConsumer() {
		return new KafkaConsumer<>(
			Map.of("bootstrap.servers", kafka.getBootstrapServers(), "group.id", "test", "auto.offset.reset", "earliest"),
			new StringDeserializer(),
			new StringDeserializer()
		);
	}

	private UUID createPayment() {
		return paymentService.createPayment(new CreatePaymentRequest(contractId, memberId, "010-1111-1111", 10_000L));
	}

	private Payment findPayment(UUID contractId) {
		return paymentRepository.findByContractId(contractId).orElseThrow();
	}
}
