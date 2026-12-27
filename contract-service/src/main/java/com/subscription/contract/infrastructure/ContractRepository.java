package com.subscription.contract.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.subscription.contract.domain.Contract;

import jakarta.persistence.LockModeType;

public interface ContractRepository extends JpaRepository<Contract, UUID> {

	/** 같은 계약의 시작과 취소가 동시에 처리되는 것을 막는다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Contract> findForUpdateById(UUID id);

	/** 회원의 계약을 한꺼번에 바꾸는 동안 결제 결과가 끼어드는 것을 막는다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<Contract> findForUpdateByMemberId(UUID memberId);
}
