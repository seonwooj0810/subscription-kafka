package com.subscription.payment.presentation.dto.in;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreatePaymentRequest(
	@NotNull UUID contractId,
	@NotNull UUID memberId,
	@NotBlank String phoneNumber,
	@NotNull @Positive Long amount
) {
}
