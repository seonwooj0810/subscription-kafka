package com.subscription.payment.presentation;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.subscription.payment.application.PaymentService;
import com.subscription.payment.presentation.dto.in.MemberPhoneChangedMessage;
import com.subscription.payment.presentation.dto.in.MemberWithdrawnMessage;

import lombok.RequiredArgsConstructor;

/** 회원 서비스가 Kafka로 보낸 이벤트를 받는다. */
@Component
@RequiredArgsConstructor
public class MemberEventListener {

	private final PaymentService paymentService;

	@KafkaListener(
		topics = "member-phone-changed",
		properties = "spring.json.value.default.type=com.subscription.payment.presentation.dto.in.MemberPhoneChangedMessage"
	)
	public void changePhoneNumber(MemberPhoneChangedMessage message) {
		paymentService.changePhoneNumber(message);
	}

	@KafkaListener(
		topics = "member-withdrawn",
		properties = "spring.json.value.default.type=com.subscription.payment.presentation.dto.in.MemberWithdrawnMessage"
	)
	public void cancelPayments(MemberWithdrawnMessage message) {
		paymentService.cancelPayments(message.memberId());
	}
}
