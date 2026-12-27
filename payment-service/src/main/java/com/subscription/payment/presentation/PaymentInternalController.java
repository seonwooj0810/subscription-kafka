package com.subscription.payment.presentation;

import java.util.UUID;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.subscription.payment.application.PaymentService;
import com.subscription.payment.presentation.dto.in.ChangePhoneNumberRequest;
import com.subscription.payment.presentation.dto.in.CreatePaymentRequest;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/** 다른 서비스가 부르는 API. Kafka로 바꾸면 컨슈머가 대신한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal")
public class PaymentInternalController {

	private final PaymentService paymentService;

	@PostMapping("/payments")
	public UUID createPayment(@RequestBody @Valid CreatePaymentRequest request) {
		return paymentService.createPayment(request);
	}

	@PatchMapping("/members/{memberId}/payments")
	public void changePhoneNumber(@PathVariable UUID memberId, @RequestBody @Valid ChangePhoneNumberRequest request) {
		paymentService.changePhoneNumber(memberId, request);
	}

	@PostMapping("/members/{memberId}/payments/cancel")
	public void cancelPayments(@PathVariable UUID memberId) {
		paymentService.cancelPayments(memberId);
	}
}
