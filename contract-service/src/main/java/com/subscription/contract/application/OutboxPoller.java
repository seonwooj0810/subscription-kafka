package com.subscription.contract.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.subscription.contract.domain.OutboxEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 1초마다 Outbox를 읽어 Kafka로 보낸다.
 *
 * 보내는 동안 행을 잠가 두려고 전체를 한 트랜잭션으로 묶는다.
 * 1초 간격으로 5번 실패하면 FAILED로 끝나고 다시 보내지 않는 약점은 일부러 남겼다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

	private final OutboxService outboxService;
	private final EventSender eventSender;

	@Scheduled(fixedDelayString = "${outbox.poll-interval:1s}")
	@Transactional
	public void sendPending() {
		outboxService.lockPending().forEach(this::send);
	}

	private void send(OutboxEvent event) {
		try {
			eventSender.send(event);
			outboxService.markProcessed(event.getId());
		} catch (Exception e) {
			log.warn("이벤트 전송 실패. id={} type={} 원인={}", event.getId(), event.getType(), e.getMessage());
			outboxService.recordFailure(event.getId());
		}
	}
}
