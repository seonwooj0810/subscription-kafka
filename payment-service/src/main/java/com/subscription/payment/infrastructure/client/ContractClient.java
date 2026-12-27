package com.subscription.payment.infrastructure.client;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.PostExchange;

public interface ContractClient {

	@PostExchange("/internal/contracts/{contractId}/activate")
	void activateContract(@PathVariable UUID contractId);

	@PostExchange("/internal/contracts/{contractId}/cancel")
	void cancelContract(@PathVariable UUID contractId);
}
