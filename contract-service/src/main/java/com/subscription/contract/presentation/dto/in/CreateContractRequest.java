package com.subscription.contract.presentation.dto.in;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateContractRequest(
	@NotNull UUID memberId,
	@NotBlank String planName,
	@NotNull @Positive Long amount
) {
}
