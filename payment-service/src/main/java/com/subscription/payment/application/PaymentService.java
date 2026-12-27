package com.subscription.payment.application;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.subscription.payment.domain.EventType;
import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.domain.Payment;
import com.subscription.payment.infrastructure.OutboxEventRepository;
import com.subscription.payment.infrastructure.PaymentRepository;
import com.subscription.payment.presentation.dto.in.ChangePhoneNumberRequest;
import com.subscription.payment.presentation.dto.in.CreatePaymentRequest;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class PaymentService {

	private final PaymentRepository paymentRepository;
	private final OutboxEventRepository outboxEventRepository;

	/** 계약 서비스가 같은 계약을 다시 보내도 결제는 하나만 만든다. */
	public UUID createPayment(CreatePaymentRequest request) {
		return paymentRepository.findByContractId(request.contractId())
			.orElseGet(() -> paymentRepository.save(Payment.create(
				request.contractId(),
				request.memberId(),
				request.phoneNumber(),
				request.amount()
			)))
			.getId();
	}

	public UUID completePayment(UUID contractId) {
		Payment payment = findForUpdate(contractId);
		payment.complete();
		outboxEventRepository.save(OutboxEvent.from(EventType.PAYMENT_COMPLETED, payment));
		return payment.getId();
	}

	public UUID failPayment(UUID contractId) {
		Payment payment = findForUpdate(contractId);
		payment.fail();
		outboxEventRepository.save(OutboxEvent.from(EventType.PAYMENT_FAILED, payment));
		return payment.getId();
	}

	public void changePhoneNumber(UUID memberId, ChangePhoneNumberRequest request) {
		paymentRepository.findForUpdateByMemberId(memberId)
			.forEach(payment -> payment.changePhoneNumber(request.phoneNumber()));
	}

	public void cancelPayments(UUID memberId) {
		paymentRepository.findForUpdateByMemberId(memberId).forEach(Payment::cancelIfPending);
	}

	private Payment findForUpdate(UUID contractId) {
		return paymentRepository.findForUpdateByContractId(contractId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."));
	}
}
