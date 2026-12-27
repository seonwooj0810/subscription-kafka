package com.subscription.contract.presentation.dto.in;

import java.util.UUID;

public record MemberPhoneChangedMessage(UUID memberId, String phoneNumber) {
}
