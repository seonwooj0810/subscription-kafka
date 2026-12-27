package com.subscription.contract.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

import com.subscription.contract.domain.ProcessedEvent;

public interface ProcessedEventRepository extends Repository<ProcessedEvent, UUID> {

	/** 처음 보는 이벤트면 1, 이미 처리한 이벤트면 0을 돌려준다. */
	@Modifying
	@NativeQuery("insert into processed_event (event_id, processed_at) values (:eventId, now()) on conflict do nothing")
	int insertIfAbsent(UUID eventId);
}
