package com.subscription.contract.presentation;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.subscription.contract.application.ContractFacade;
import com.subscription.contract.application.ContractService;
import com.subscription.contract.presentation.dto.in.CreateContractRequest;
import com.subscription.contract.presentation.dto.out.ContractDetailResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/contracts")
public class ContractController {

	private final ContractFacade contractFacade;
	private final ContractService contractService;

	@GetMapping("/{contractId}")
	public ContractDetailResponse getContract(@PathVariable UUID contractId) {
		return contractService.getContract(contractId);
	}

	@PostMapping
	public UUID createContract(@RequestBody @Valid CreateContractRequest request) {
		return contractFacade.createContract(request);
	}
}
