package com.subscription.contract.domain;

import static lombok.AccessLevel.PROTECTED;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 이미 처리한 이벤트. ProcessedEventRepository의 insert로만 만든다. */
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class ProcessedEvent {

	@Id
	private UUID eventId;

	private Instant processedAt;
}
