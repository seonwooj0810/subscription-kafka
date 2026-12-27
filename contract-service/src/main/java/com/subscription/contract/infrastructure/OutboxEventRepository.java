package com.subscription.contract.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import com.subscription.contract.domain.OutboxEvent;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	/** 다른 폴러가 잡은 행은 건너뛴다. 서비스를 여러 개 띄워도 같은 이벤트를 함께 보내지 않는다. */
	@NativeQuery("""
		select * from outbox_event
		where status = 'PENDING'
		order by created_at
		limit 100
		for update skip locked
		""")
	List<OutboxEvent> lockPending();
}
