package com.subscription.payment.presentation.dto.in;

import java.util.UUID;

public record ContractCreatedMessage(UUID contractId, UUID memberId, String phoneNumber, Long amount) {
}
