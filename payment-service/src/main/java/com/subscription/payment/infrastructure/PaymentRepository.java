package com.subscription.payment.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.subscription.payment.domain.Payment;

import jakarta.persistence.LockModeType;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

	Optional<Payment> findByContractId(UUID contractId);

	/** 같은 결제를 동시에 완료해 이벤트가 두 번 저장되는 것을 막는다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Payment> findForUpdateByContractId(UUID contractId);

	/** 탈퇴로 취소하는 동안 결제가 완료되는 것을 막는다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<Payment> findForUpdateByMemberId(UUID memberId);
}
