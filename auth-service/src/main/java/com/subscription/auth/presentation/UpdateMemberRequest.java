package com.subscription.auth.presentation;

import jakarta.validation.constraints.NotBlank;

public record UpdateMemberRequest(
	@NotBlank String phoneNumber
) {
}
