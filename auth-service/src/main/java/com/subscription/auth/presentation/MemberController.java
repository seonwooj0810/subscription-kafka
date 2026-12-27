package com.subscription.auth.presentation;

import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.subscription.auth.application.MemberService;
import com.subscription.auth.presentation.dto.in.CreateMemberRequest;
import com.subscription.auth.presentation.dto.in.UpdateMemberRequest;
import com.subscription.auth.presentation.dto.out.MemberDetailResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/members")
public class MemberController {

	private final MemberService memberService;

	@GetMapping("/{memberId}")
	public MemberDetailResponse getMember(@PathVariable UUID memberId) {
		return memberService.getActiveMember(memberId);
	}

	@PostMapping
	public UUID createMember(@RequestBody @Valid CreateMemberRequest request) {
		return memberService.createMember(request);
	}

	@PatchMapping("/{memberId}")
	public UUID updateMember(@PathVariable UUID memberId, @RequestBody @Valid UpdateMemberRequest request) {
		return memberService.updateMember(memberId, request);
	}

	@DeleteMapping("/{memberId}")
	public UUID withdrawMember(@PathVariable UUID memberId) {
		return memberService.withdrawMember(memberId);
	}
}
