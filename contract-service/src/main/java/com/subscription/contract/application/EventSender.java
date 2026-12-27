package com.subscription.contract.application;

import org.springframework.stereotype.Component;

import com.subscription.contract.domain.OutboxEvent;
import com.subscription.contract.infrastructure.client.PaymentClient;
import com.subscription.contract.infrastructure.client.PaymentClient.CreatePaymentRequest;

import lombok.RequiredArgsConstructor;

/** 계약 이벤트를 받을 서비스를 부른다. */
@Component
@RequiredArgsConstructor
public class EventSender {

	private final PaymentClient paymentClient;

	public void send(OutboxEvent event) {
		switch (event.getType()) {
			case CONTRACT_CREATED -> paymentClient.createPayment(CreatePaymentRequest.from(event));
		}
	}
}
