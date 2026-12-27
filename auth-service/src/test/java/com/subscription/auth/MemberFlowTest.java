package com.subscription.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.subscription.auth.application.MemberService;
import com.subscription.auth.application.OutboxPoller;
import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.domain.OutboxStatus;
import com.subscription.auth.infrastructure.OutboxEventRepository;
import com.subscription.auth.infrastructure.client.ContractClient;
import com.subscription.auth.infrastructure.client.PaymentClient;
import com.subscription.auth.infrastructure.client.dto.out.ChangePhoneNumberRequest;
import com.subscription.auth.presentation.dto.in.CreateMemberRequest;
import com.subscription.auth.presentation.dto.in.UpdateMemberRequest;

// 폴러가 끼어들지 않게 주기를 길게 두고, 필요할 때 직접 부른다
@SpringBootTest(properties = "outbox.poll-interval=1h")
@Testcontainers
class MemberFlowTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@MockitoBean
	ContractClient contractClient;
	@MockitoBean
	PaymentClient paymentClient;
	@Autowired
	MemberService memberService;
	@Autowired
	OutboxPoller outboxPoller;
	@Autowired
	OutboxEventRepository outboxEventRepository;

	@Test
	void 번호를_바꾸면_계약과_결제_서비스에_알린다() {
		UUID memberId = createMember();

		memberService.updateMember(memberId, new UpdateMemberRequest("010-2222-2222"));
		outboxPoller.sendPending();

		ChangePhoneNumberRequest expected = new ChangePhoneNumberRequest("010-2222-2222");
		verify(contractClient).changePhoneNumber(memberId, expected);
		verify(paymentClient).changePhoneNumber(memberId, expected);
		assertThat(findEvent(memberId).getStatus()).isEqualTo(OutboxStatus.PROCESSED);
	}

	@Test
	void 탈퇴하면_계약과_결제를_취소하라고_알린다() {
		UUID memberId = createMember();

		memberService.withdrawMember(memberId);
		outboxPoller.sendPending();

		verify(contractClient).cancelContracts(memberId);
		verify(paymentClient).cancelPayments(memberId);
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
	void 결제_서비스가_5번_실패하면_포기하고_그동안_계약_서비스는_5번_불린다() {
		UUID memberId = createMember();
		doThrow(new RuntimeException("연결 실패")).when(paymentClient).changePhoneNumber(eq(memberId), any());
		memberService.updateMember(memberId, new UpdateMemberRequest("010-2222-2222"));

		for (int i = 0; i < 5; i++) {
			outboxPoller.sendPending();
		}

		assertThat(findEvent(memberId).getStatus()).isEqualTo(OutboxStatus.FAILED);
		verify(contractClient, times(5)).changePhoneNumber(eq(memberId), any());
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
