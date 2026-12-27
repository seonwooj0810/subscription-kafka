package com.subscription.contract.infrastructure.client;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

import com.subscription.contract.infrastructure.client.dto.in.MemberResponse;

/** 계약을 만들 때 회원 정보가 바로 필요하다. 이런 조회는 Kafka로 바꾸지 않는다. */
public interface AuthClient {

	@GetExchange("/api/v1/members/{memberId}")
	MemberResponse getMember(@PathVariable UUID memberId);
}
