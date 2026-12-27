package com.subscription.auth.infrastructure.kafka.dto.out;

import java.util.UUID;

import com.subscription.auth.domain.OutboxEvent;

public record MemberPhoneChangedMessage(UUID eventId, UUID memberId, String phoneNumber) {

	public static MemberPhoneChangedMessage from(OutboxEvent event) {
		return new MemberPhoneChangedMessage(event.getId(), event.getMemberId(), event.getPhoneNumber());
	}
}
