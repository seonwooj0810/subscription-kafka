package com.subscription.payment.domain;

import static jakarta.persistence.EnumType.STRING;
import static lombok.AccessLevel.PROTECTED;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Payment {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	private UUID contractId;

	private UUID memberId;

	/** 영수증을 보낼 번호. */
	private String payerPhoneNumber;

	private long amount;

	@Enumerated(STRING)
	private PaymentStatus status;

	private Instant createdAt;

	public static Payment create(UUID contractId, UUID memberId, String payerPhoneNumber, long amount) {
		Payment payment = new Payment();
		payment.contractId = contractId;
		payment.memberId = memberId;
		payment.payerPhoneNumber = payerPhoneNumber;
		payment.amount = amount;
		payment.status = PaymentStatus.PENDING;
		payment.createdAt = Instant.now();
		return payment;
	}

	public void complete() {
		requirePending();
		status = PaymentStatus.COMPLETED;
	}

	public void fail() {
		requirePending();
		status = PaymentStatus.FAILED;
	}

	/** 아직 결제하지 않은 건만 취소한다. */
	public void cancelIfPending() {
		if (status == PaymentStatus.PENDING) {
			status = PaymentStatus.CANCELLED;
		}
	}

	public void changePhoneNumber(String phoneNumber) {
		payerPhoneNumber = phoneNumber;
	}

	private void requirePending() {
		if (status != PaymentStatus.PENDING) {
			throw new IllegalStateException("이미 끝난 결제입니다. status=" + status);
		}
	}
}
