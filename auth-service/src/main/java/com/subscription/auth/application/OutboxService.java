package com.subscription.auth.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.infrastructure.OutboxEventRepository;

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
