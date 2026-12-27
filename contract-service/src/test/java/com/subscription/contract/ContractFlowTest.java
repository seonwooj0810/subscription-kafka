package com.subscription.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.UUID;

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
import com.subscription.contract.infrastructure.client.AuthClient;
import com.subscription.contract.infrastructure.client.PaymentClient;
import com.subscription.contract.infrastructure.client.dto.in.MemberResponse;
import com.subscription.contract.infrastructure.client.dto.out.CreatePaymentRequest;
import com.subscription.contract.presentation.dto.in.ChangePhoneNumberRequest;
import com.subscription.contract.presentation.dto.in.CreateContractRequest;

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
	@MockitoBean
	PaymentClient paymentClient;
	@Autowired
	ContractFacade contractFacade;
	@Autowired
	ContractService contractService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	KafkaTemplate<String, String> kafkaTemplate;

	private final UUID memberId = UUID.randomUUID();

	@Test
	void 계약하면_회원_번호를_담아_결제_서비스에_알린다() {
		UUID contractId = createContract();

		outboxPoller.sendPending();

		verify(paymentClient).createPayment(
			new CreatePaymentRequest(contractId, memberId, "010-1111-1111", 10_000L)
		);
	}

	@Test
	void 결제_완료_메시지를_받으면_계약을_시작한다() {
		UUID contractId = createContract();

		kafkaTemplate.send("payment-completed", contractId.toString(), "{\"contractId\":\"%s\"}".formatted(contractId));

		await().atMost(Duration.ofSeconds(20))
			.untilAsserted(() -> assertThat(status(contractId)).isEqualTo(ContractStatus.ACTIVE));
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

		contractService.changePhoneNumber(memberId, new ChangePhoneNumberRequest("010-2222-2222"));

		assertThat(contractService.getContract(contractId).contractorPhoneNumber()).isEqualTo("010-2222-2222");
	}

	@Test
	void 회원이_탈퇴하면_시작된_계약도_취소한다() {
		UUID contractId = createContract();
		contractService.activateContract(contractId);

		contractService.cancelContracts(memberId);

		assertThat(status(contractId)).isEqualTo(ContractStatus.CANCELLED);
	}

	private UUID createContract() {
		when(authClient.getMember(memberId)).thenReturn(new MemberResponse(memberId, "010-1111-1111"));
		return contractFacade.createContract(new CreateContractRequest(memberId, "기본 구독", 10_000L));
	}

	private ContractStatus status(UUID contractId) {
		return contractService.getContract(contractId).status();
	}
}
