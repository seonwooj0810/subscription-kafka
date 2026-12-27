package com.subscription.contract.presentation.dto.out;

import java.util.UUID;

import com.subscription.contract.domain.Contract;
import com.subscription.contract.domain.ContractStatus;

public record ContractDetailResponse(
	UUID id,
	UUID memberId,
	String contractorPhoneNumber,
	String planName,
	Long amount,
	ContractStatus status
) {

	public static ContractDetailResponse from(Contract contract) {
		return new ContractDetailResponse(
			contract.getId(),
			contract.getMemberId(),
			contract.getContractorPhoneNumber(),
			contract.getPlanName(),
			contract.getAmount(),
			contract.getStatus()
		);
	}
}
