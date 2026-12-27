package com.subscription.contract.domain;

import static lombok.AccessLevel.PROTECTED;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 계약자 연락처가 바뀐 이력. */
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class PhoneNumberHistory {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	private UUID contractId;

	private String phoneNumber;

	private Instant createdAt;

	public static PhoneNumberHistory from(Contract contract) {
		PhoneNumberHistory history = new PhoneNumberHistory();
		history.contractId = contract.getId();
		history.phoneNumber = contract.getContractorPhoneNumber();
		history.createdAt = Instant.now();
		return history;
	}
}
