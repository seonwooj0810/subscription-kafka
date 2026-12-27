package com.subscription.contract.domain;

import static jakarta.persistence.EnumType.STRING;
import static lombok.AccessLevel.PROTECTED;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 구독 계약. 결제가 끝나면 시작된다. */
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Contract {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	private UUID memberId;

	private String contractorPhoneNumber;

	private String planName;

	private long amount;

	@Enumerated(STRING)
	private ContractStatus status;

	private Instant createdAt;

	public static Contract create(UUID memberId, String contractorPhoneNumber, String planName, long amount) {
		Contract contract = new Contract();
		contract.memberId = memberId;
		contract.contractorPhoneNumber = contractorPhoneNumber;
		contract.planName = planName;
		contract.amount = amount;
		contract.status = ContractStatus.PENDING;
		contract.createdAt = Instant.now();
		return contract;
	}

	/** 같은 알림이 다시 와도 결과가 같다. */
	public void activate() {
		if (status == ContractStatus.CANCELLED) {
			throw new IllegalStateException("취소된 계약입니다.");
		}
		status = ContractStatus.ACTIVE;
	}

	/** 같은 알림이 다시 와도 결과가 같다. */
	public void cancel() {
		status = ContractStatus.CANCELLED;
	}

	public void changePhoneNumber(String phoneNumber) {
		contractorPhoneNumber = phoneNumber;
	}
}
