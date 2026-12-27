package com.subscription.contract.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.subscription.contract.domain.OutboxEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 1초마다 Outbox를 읽어 다른 서비스의 API를 부른다.
 *
 * 개선 전 상태라 약점을 일부러 남겼다.
 * - 1초 간격으로 5번 실패하면 FAILED로 끝나고 다시 보내지 않는다.
 * - 행을 잠그지 않아, 이 서비스를 2개 띄우면 같은 이벤트를 함께 보낸다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

	private final OutboxService outboxService;
	private final EventSender eventSender;

	@Scheduled(fixedDelayString = "${outbox.poll-interval:1s}")
	public void sendPending() {
		outboxService.findPending().forEach(this::send);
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
