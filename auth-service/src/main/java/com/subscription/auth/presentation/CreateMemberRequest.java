package com.subscription.auth.presentation;

import jakarta.validation.constraints.NotBlank;

public record CreateMemberRequest(
	@NotBlank String name,
	@NotBlank String phoneNumber
) {
}
