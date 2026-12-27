package com.subscription.payment.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.domain.OutboxStatus;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	List<OutboxEvent> findByStatusOrderByCreatedAt(OutboxStatus status);
}
