package com.subscription.contract.application;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.subscription.contract.domain.Contract;
import com.subscription.contract.domain.EventType;
import com.subscription.contract.domain.OutboxEvent;
import com.subscription.contract.domain.PhoneNumberHistory;
import com.subscription.contract.infrastructure.ContractRepository;
import com.subscription.contract.infrastructure.OutboxEventRepository;
import com.subscription.contract.infrastructure.PhoneNumberHistoryRepository;
import com.subscription.contract.presentation.dto.in.ChangePhoneNumberRequest;
import com.subscription.contract.presentation.dto.in.CreateContractRequest;
import com.subscription.contract.presentation.dto.out.ContractDetailResponse;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class ContractService {

	private final ContractRepository contractRepository;
	private final PhoneNumberHistoryRepository phoneNumberHistoryRepository;
	private final OutboxEventRepository outboxEventRepository;

	@Transactional(readOnly = true)
	public ContractDetailResponse getContract(UUID contractId) {
		return contractRepository.findById(contractId)
			.map(ContractDetailResponse::from)
			.orElseThrow(this::notFound);
	}

	public UUID createContract(CreateContractRequest request, String phoneNumber) {
		Contract contract = contractRepository.save(
			Contract.create(request.memberId(), phoneNumber, request.planName(), request.amount())
		);
		outboxEventRepository.save(OutboxEvent.from(EventType.CONTRACT_CREATED, contract));
		return contract.getId();
	}

	public void activateContract(UUID contractId) {
		findForUpdate(contractId).activate();
	}

	public void cancelContract(UUID contractId) {
		findForUpdate(contractId).cancel();
	}

	/** 개선 전 상태라 중복을 거르지 않는다. 같은 알림이 두 번 오면 이력도 두 번 남는다. */
	public void changePhoneNumber(UUID memberId, ChangePhoneNumberRequest request) {
		contractRepository.findForUpdateByMemberId(memberId).forEach(contract -> {
			contract.changePhoneNumber(request.phoneNumber());
			phoneNumberHistoryRepository.save(PhoneNumberHistory.from(contract));
		});
	}

	public void cancelContracts(UUID memberId) {
		contractRepository.findForUpdateByMemberId(memberId).forEach(Contract::cancel);
	}

	private Contract findForUpdate(UUID contractId) {
		return contractRepository.findForUpdateById(contractId).orElseThrow(this::notFound);
	}

	private ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "계약을 찾을 수 없습니다.");
	}
}
