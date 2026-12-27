package com.subscription.auth.application;

import org.springframework.stereotype.Component;

import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.infrastructure.client.ContractClient;
import com.subscription.auth.infrastructure.client.PaymentClient;
import com.subscription.auth.infrastructure.client.dto.out.ChangePhoneNumberRequest;

import lombok.RequiredArgsConstructor;

/**
 * 회원 이벤트를 받을 서비스를 하나씩 부른다. 받는 서비스가 늘면 이 클래스를 고쳐야 한다.
 * 뒤의 호출이 실패하면 다음 재시도에서 앞의 서비스도 다시 부른다.
 */
@Component
@RequiredArgsConstructor
public class EventSender {

	private final ContractClient contractClient;
	private final PaymentClient paymentClient;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case MEMBER_PHONE_CHANGED -> {
				ChangePhoneNumberRequest request = new ChangePhoneNumberRequest(event.getPhoneNumber());
				contractClient.changePhoneNumber(event.getMemberId(), request);
				paymentClient.changePhoneNumber(event.getMemberId(), request);
			}
			case MEMBER_WITHDRAWN -> {
				contractClient.cancelContracts(event.getMemberId());
				paymentClient.cancelPayments(event.getMemberId());
			}
		}
	}
}
