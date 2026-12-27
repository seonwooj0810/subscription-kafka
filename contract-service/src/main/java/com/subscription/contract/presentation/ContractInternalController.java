package com.subscription.contract.presentation;

import java.util.UUID;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.subscription.contract.application.ContractService;
import com.subscription.contract.presentation.dto.in.ChangePhoneNumberRequest;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/** 다른 서비스가 부르는 API. Kafka로 바꾸면 컨슈머가 대신한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal")
public class ContractInternalController {

	private final ContractService contractService;

	@PostMapping("/contracts/{contractId}/activate")
	public void activateContract(@PathVariable UUID contractId) {
		contractService.activateContract(contractId);
	}

	@PostMapping("/contracts/{contractId}/cancel")
	public void cancelContract(@PathVariable UUID contractId) {
		contractService.cancelContract(contractId);
	}

	@PatchMapping("/members/{memberId}/contracts")
	public void changePhoneNumber(@PathVariable UUID memberId, @RequestBody @Valid ChangePhoneNumberRequest request) {
		contractService.changePhoneNumber(memberId, request);
	}

	@PostMapping("/members/{memberId}/contracts/cancel")
	public void cancelContracts(@PathVariable UUID memberId) {
		contractService.cancelContracts(memberId);
	}
}
