package com.subscription.contract.infrastructure.kafka.dto.out;

import java.util.UUID;

import com.subscription.contract.domain.OutboxEvent;

public record ContractCreatedMessage(UUID contractId, UUID memberId, String phoneNumber, Long amount) {

	public static ContractCreatedMessage from(OutboxEvent event) {
		return new ContractCreatedMessage(
			event.getContractId(),
			event.getMemberId(),
			event.getPhoneNumber(),
			event.getAmount()
		);
	}
}
