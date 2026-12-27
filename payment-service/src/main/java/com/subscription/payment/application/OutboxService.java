package com.subscription.payment.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.infrastructure.OutboxEventRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class OutboxService {

	private final OutboxEventRepository outboxEventRepository;

	public List<OutboxEvent> lockPending() {
		return outboxEventRepository.lockPending();
	}

	public void markProcessed(UUID eventId) {
		outboxEventRepository.findById(eventId).ifPresent(OutboxEvent::markProcessed);
	}

	public void recordFailure(UUID eventId) {
		outboxEventRepository.findById(eventId).ifPresent(OutboxEvent::recordFailure);
	}
}
