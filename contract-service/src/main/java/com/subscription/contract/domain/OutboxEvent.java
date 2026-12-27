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

/** 다른 서비스에 알릴 일. 상태 변경과 같은 트랜잭션에 저장해, 저장은 됐는데 알림이 빠지는 일을 막는다. */
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class OutboxEvent {

	private static final int MAX_RETRY = 5;

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	@Enumerated(STRING)
	private EventType type;

	private UUID contractId;

	private UUID memberId;

	private String phoneNumber;

	private long amount;

	@Enumerated(STRING)
	private OutboxStatus status;

	private int retryCount;

	private Instant createdAt;

	private Instant processedAt;

	public static OutboxEvent from(EventType type, Contract contract) {
		OutboxEvent event = new OutboxEvent();
		event.type = type;
		event.contractId = contract.getId();
		event.memberId = contract.getMemberId();
		event.phoneNumber = contract.getContractorPhoneNumber();
		event.amount = contract.getAmount();
		event.status = OutboxStatus.PENDING;
		event.createdAt = Instant.now();
		return event;
	}

	public void markProcessed() {
		status = OutboxStatus.PROCESSED;
		processedAt = Instant.now();
	}

	public void recordFailure() {
		retryCount++;
		if (retryCount >= MAX_RETRY) {
			status = OutboxStatus.FAILED;
		}
	}
}
