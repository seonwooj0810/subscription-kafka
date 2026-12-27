package com.subscription.payment.infrastructure.kafka.dto.out;

import java.util.UUID;

public record PaymentFailedMessage(UUID contractId) {
}
