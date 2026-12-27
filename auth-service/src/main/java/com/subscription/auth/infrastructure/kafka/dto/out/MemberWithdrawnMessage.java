package com.subscription.auth.infrastructure.kafka.dto.out;

import java.util.UUID;

public record MemberWithdrawnMessage(UUID memberId) {
}
