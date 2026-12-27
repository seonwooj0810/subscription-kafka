package com.subscription.contract.infrastructure.client.dto.out;

import java.util.UUID;

import com.subscription.contract.domain.OutboxEvent;

public record CreatePaymentRequest(UUID contractId, UUID memberId, String phoneNumber, Long amount) {

	public static CreatePaymentRequest from(OutboxEvent event) {
		return new CreatePaymentRequest(
			event.getContractId(),
			event.getMemberId(),
			event.getPhoneNumber(),
			event.getAmount()
		);
	}
}
