package com.subscription.contract.presentation;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.subscription.contract.application.ContractService;
import com.subscription.contract.presentation.dto.in.MemberPhoneChangedMessage;
import com.subscription.contract.presentation.dto.in.MemberWithdrawnMessage;

import lombok.RequiredArgsConstructor;

/** 회원 서비스가 Kafka로 보낸 이벤트를 받는다. */
@Component
@RequiredArgsConstructor
public class MemberEventListener {

	private final ContractService contractService;

	@KafkaListener(
		topics = "member-phone-changed",
		properties = "spring.json.value.default.type=com.subscription.contract.presentation.dto.in.MemberPhoneChangedMessage"
	)
	public void changePhoneNumber(MemberPhoneChangedMessage message) {
		contractService.changePhoneNumber(message);
	}

	@KafkaListener(
		topics = "member-withdrawn",
		properties = "spring.json.value.default.type=com.subscription.contract.presentation.dto.in.MemberWithdrawnMessage"
	)
	public void cancelContracts(MemberWithdrawnMessage message) {
		contractService.cancelContracts(message.memberId());
	}
}
