package com.subscription.auth.application;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.subscription.auth.domain.EventType;
import com.subscription.auth.domain.Member;
import com.subscription.auth.domain.OutboxEvent;
import com.subscription.auth.infrastructure.MemberRepository;
import com.subscription.auth.infrastructure.OutboxEventRepository;
import com.subscription.auth.presentation.dto.in.CreateMemberRequest;
import com.subscription.auth.presentation.dto.in.UpdateMemberRequest;
import com.subscription.auth.presentation.dto.out.MemberDetailResponse;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class MemberService {

	private final MemberRepository memberRepository;
	private final OutboxEventRepository outboxEventRepository;

	/** 탈퇴한 회원이면 409로 거절한다. */
	@Transactional(readOnly = true)
	public MemberDetailResponse getActiveMember(UUID memberId) {
		Member member = memberRepository.findById(memberId).orElseThrow(this::notFound);
		member.requireActive();
		return MemberDetailResponse.from(member);
	}

	public UUID createMember(CreateMemberRequest request) {
		return memberRepository.save(Member.create(request.name(), request.phoneNumber())).getId();
	}

	public UUID updateMember(UUID memberId, UpdateMemberRequest request) {
		Member member = findForUpdate(memberId);
		member.changePhoneNumber(request.phoneNumber());
		outboxEventRepository.save(OutboxEvent.from(EventType.MEMBER_PHONE_CHANGED, member));
		return memberId;
	}

	public UUID withdrawMember(UUID memberId) {
		Member member = findForUpdate(memberId);
		member.withdraw();
		outboxEventRepository.save(OutboxEvent.from(EventType.MEMBER_WITHDRAWN, member));
		return memberId;
	}

	private Member findForUpdate(UUID memberId) {
		return memberRepository.findForUpdateById(memberId).orElseThrow(this::notFound);
	}

	private ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다.");
	}
}
