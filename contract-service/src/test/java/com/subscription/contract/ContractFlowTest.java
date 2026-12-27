package com.subscription.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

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
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.subscription.contract.application.ContractFacade;
import com.subscription.contract.application.ContractService;
import com.subscription.contract.application.OutboxPoller;
import com.subscription.contract.domain.ContractStatus;
import com.subscription.contract.infrastructure.PhoneNumberHistoryRepository;
import com.subscription.contract.infrastructure.client.AuthClient;
import com.subscription.contract.infrastructure.client.dto.in.MemberResponse;
import com.subscription.contract.presentation.dto.in.CreateContractRequest;
import com.subscription.contract.presentation.dto.in.MemberPhoneChangedMessage;

// 폴러가 끼어들지 않게 주기를 길게 두고, 필요할 때 직접 부른다
@SpringBootTest(properties = "outbox.poll-interval=1h")
@Testcontainers
class ContractFlowTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@Container
	@ServiceConnection
	static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.2");

	@MockitoBean
	AuthClient authClient;
	@Autowired
	ContractFacade contractFacade;
	@Autowired
	ContractService contractService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	KafkaTemplate<String, Object> kafkaTemplate;
	@Autowired
	PhoneNumberHistoryRepository phoneNumberHistoryRepository;

	private final UUID memberId = UUID.randomUUID();

	@Test
	void 계약하면_회원_번호를_담아_Kafka에_보낸다() {
		UUID contractId = createContract();

		outboxPoller.sendPending();

		assertThat(receive("contract-created", contractId)).isEqualTo(
			"{\"contractId\":\"%s\",\"memberId\":\"%s\",\"phoneNumber\":\"010-1111-1111\",\"amount\":10000}"
				.formatted(contractId, memberId)
		);
	}

	@Test
	void 결제_완료_메시지를_받으면_계약을_시작한다() {
		UUID contractId = createContract();

		kafkaTemplate.send("payment-completed", contractId.toString(), Map.of("contractId", contractId));

		awaitStatus(contractId, ContractStatus.ACTIVE);
	}

	@Test
	void 결제_실패나_탈퇴_메시지를_받으면_계약을_취소한다() {
		UUID failedContractId = createContract();
		kafkaTemplate.send("payment-failed", Map.of("contractId", failedContractId));
		awaitStatus(failedContractId, ContractStatus.CANCELLED);

		UUID withdrawnContractId = createContract();
		kafkaTemplate.send("member-withdrawn", Map.of("memberId", memberId));
		awaitStatus(withdrawnContractId, ContractStatus.CANCELLED);
	}

	@Test
	void 결제_완료_알림이_두_번_와도_계약은_시작_상태다() {
		UUID contractId = createContract();

		contractService.activateContract(contractId);
		contractService.activateContract(contractId);

		assertThat(status(contractId)).isEqualTo(ContractStatus.ACTIVE);
	}

	@Test
	void 취소된_계약은_시작할_수_없다() {
		UUID contractId = createContract();
		contractService.cancelContract(contractId);

		assertThatThrownBy(() -> contractService.activateContract(contractId))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 회원_번호가_바뀌면_계약자_번호도_바뀐다() {
		UUID contractId = createContract();

		contractService.changePhoneNumber(new MemberPhoneChangedMessage(UUID.randomUUID(), memberId, "010-2222-2222"));

		assertThat(contractService.getContract(contractId).contractorPhoneNumber()).isEqualTo("010-2222-2222");
	}

	@Test
	void 같은_번호_변경이_두_번_와도_이력은_한_번만_남긴다() {
		UUID contractId = createContract();
		MemberPhoneChangedMessage message = new MemberPhoneChangedMessage(UUID.randomUUID(), memberId, "010-2222-2222");

		contractService.changePhoneNumber(message);
		contractService.changePhoneNumber(message);

		assertThat(phoneNumberHistoryRepository.findAll())
			.filteredOn(history -> history.getContractId().equals(contractId))
			.hasSize(1);
	}

	@Test
	void 처리할_수_없는_메시지는_실패_토픽으로_보내고_다음_메시지를_처리한다() {
		UUID brokenKey = UUID.randomUUID();
		UUID contractId = createContract();
		UUID cancelledContractId = createContract();
		contractService.cancelContract(cancelledContractId);

		kafkaTemplate.send("payment-completed", 0, brokenKey.toString(), "계약 ID가 없는 메시지");
		kafkaTemplate.send("payment-completed", 0, cancelledContractId.toString(), Map.of("contractId", cancelledContractId));
		kafkaTemplate.send("payment-completed", 0, contractId.toString(), Map.of("contractId", contractId));

		awaitStatus(contractId, ContractStatus.ACTIVE);
		assertThat(receive("payment-completed-dlt", brokenKey)).isEqualTo("\"계약 ID가 없는 메시지\"");
		assertThat(receive("payment-completed-dlt", cancelledContractId))
			.isEqualTo("{\"contractId\":\"%s\"}".formatted(cancelledContractId));
	}

	@Test
	void 회원이_탈퇴하면_시작된_계약도_취소한다() {
		UUID contractId = createContract();
		contractService.activateContract(contractId);

		contractService.cancelContracts(memberId);

		assertThat(status(contractId)).isEqualTo(ContractStatus.CANCELLED);
	}

	private void awaitStatus(UUID contractId, ContractStatus expected) {
		await().atMost(Duration.ofSeconds(20))
			.untilAsserted(() -> assertThat(status(contractId)).isEqualTo(expected));
	}

	private String receive(String topic, UUID key) {
		Map<String, String> messages = new HashMap<>();
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(
			Map.of(
				"bootstrap.servers", kafka.getBootstrapServers(),
				"group.id", UUID.randomUUID().toString(),
				"auto.offset.reset", "earliest"
			),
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

	private UUID createContract() {
		when(authClient.getMember(memberId)).thenReturn(new MemberResponse(memberId, "010-1111-1111"));
		return contractFacade.createContract(new CreateContractRequest(memberId, "기본 구독", 10_000L));
	}

	private ContractStatus status(UUID contractId) {
		return contractService.getContract(contractId).status();
	}
}
