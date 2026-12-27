package com.subscription.auth.presentation.dto.in;

import jakarta.validation.constraints.NotBlank;

public record CreateMemberRequest(
	@NotBlank String name,
	@NotBlank String phoneNumber
) {
}
