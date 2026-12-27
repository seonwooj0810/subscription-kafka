package com.subscription.payment.presentation;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.subscription.payment.application.PaymentService;

import lombok.RequiredArgsConstructor;

/** 실제 결제사 대신 결제 결과를 정해 주는 API. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/contracts/{contractId}/payment")
public class PaymentController {

	private final PaymentService paymentService;

	@PostMapping("/complete")
	public UUID completePayment(@PathVariable UUID contractId) {
		return paymentService.completePayment(contractId);
	}

	@PostMapping("/fail")
	public UUID failPayment(@PathVariable UUID contractId) {
		return paymentService.failPayment(contractId);
	}
}
