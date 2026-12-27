package com.subscription.contract.presentation.dto.in;

import jakarta.validation.constraints.NotBlank;

/** 회원 서비스가 알려 준 새 휴대폰 번호. */
public record ChangePhoneNumberRequest(
	@NotBlank String phoneNumber
) {
}
