package com.subscription.auth.presentation.dto.in;

import jakarta.validation.constraints.NotBlank;

public record UpdateMemberRequest(
	@NotBlank String phoneNumber
) {
}
