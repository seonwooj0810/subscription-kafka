package com.subscription.contract.infrastructure.client.dto.in;

import java.util.UUID;

public record MemberResponse(UUID id, String phoneNumber) {
}
