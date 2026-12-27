package com.subscription.auth.infrastructure.client;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PatchExchange;
import org.springframework.web.service.annotation.PostExchange;

import com.subscription.auth.infrastructure.client.dto.out.ChangePhoneNumberRequest;

public interface ContractClient {

	@PatchExchange("/internal/members/{memberId}/contracts")
	void changePhoneNumber(@PathVariable UUID memberId, @RequestBody ChangePhoneNumberRequest request);

	@PostExchange("/internal/members/{memberId}/contracts/cancel")
	void cancelContracts(@PathVariable UUID memberId);
}
