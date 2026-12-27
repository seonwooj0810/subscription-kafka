package com.subscription.payment.application;

import org.springframework.stereotype.Component;

import com.subscription.payment.domain.OutboxEvent;
import com.subscription.payment.infrastructure.client.ContractClient;

import lombok.RequiredArgsConstructor;

/** 결제 이벤트를 받을 서비스를 부른다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private final ContractClient contractClient;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case PAYMENT_COMPLETED -> contractClient.activateContract(event.getContractId());
			case PAYMENT_FAILED -> contractClient.cancelContract(event.getContractId());
		}
	}
}
