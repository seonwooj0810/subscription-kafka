package com.subscription.contract.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.subscription.contract.domain.OutboxEvent;
import com.subscription.contract.domain.OutboxStatus;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	List<OutboxEvent> findByStatusOrderByCreatedAt(OutboxStatus status);
}
