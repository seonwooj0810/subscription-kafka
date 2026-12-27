package com.subscription.auth.presentation.dto.out;

import java.util.UUID;

import com.subscription.auth.domain.Member;

public record MemberDetailResponse(
	UUID id,
	String name,
	String phoneNumber
) {

	public static MemberDetailResponse from(Member member) {
		return new MemberDetailResponse(member.getId(), member.getName(), member.getPhoneNumber());
	}
}
