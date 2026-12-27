package com.subscription.auth.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.domain.OutboxStatus;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	List<OutboxEvent> findByStatusOrderByCreatedAt(OutboxStatus status);
}
