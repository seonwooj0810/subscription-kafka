package com.subscription.auth.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.domain.OutboxStatus;
import com.subscription.auth.infrastructure.OutboxEventRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class OutboxService {

	private final OutboxEventRepository outboxEventRepository;

	@Transactional(readOnly = true)
	public List<OutboxEvent> findPending() {
		return outboxEventRepository.findByStatusOrderByCreatedAt(OutboxStatus.PENDING);
	}

	public void markProcessed(UUID eventId) {
		outboxEventRepository.findById(eventId).ifPresent(OutboxEvent::markProcessed);
	}

	public void recordFailure(UUID eventId) {
		outboxEventRepository.findById(eventId).ifPresent(OutboxEvent::recordFailure);
	}
}
