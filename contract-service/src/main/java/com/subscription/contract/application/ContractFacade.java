package com.subscription.contract.application;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.subscription.contract.infrastructure.client.AuthClient;
import com.subscription.contract.infrastructure.client.dto.in.MemberResponse;
import com.subscription.contract.presentation.dto.in.CreateContractRequest;

import lombok.RequiredArgsConstructor;

/** 회원 조회가 늦어져도 DB 연결을 잡고 있지 않게, 트랜잭션 밖에서 먼저 부른다. */
@Component
@RequiredArgsConstructor
public class ContractFacade {

	private final AuthClient authClient;
	private final ContractService contractService;

	public UUID createContract(CreateContractRequest request) {
		MemberResponse member = authClient.getMember(request.memberId());
		return contractService.createContract(request, member.phoneNumber());
	}
}
