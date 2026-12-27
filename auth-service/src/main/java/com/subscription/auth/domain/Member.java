package com.subscription.auth.domain;

import static jakarta.persistence.EnumType.STRING;
import static lombok.AccessLevel.PROTECTED;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Member {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	private String name;

	private String phoneNumber;

	@Enumerated(STRING)
	private MemberStatus status;

	private Instant createdAt;

	public static Member create(String name, String phoneNumber) {
		Member member = new Member();
		member.name = name;
		member.phoneNumber = phoneNumber;
		member.status = MemberStatus.ACTIVE;
		member.createdAt = Instant.now();
		return member;
	}

	public void changePhoneNumber(String phoneNumber) {
		requireActive();
		this.phoneNumber = phoneNumber;
	}

	public void withdraw() {
		requireActive();
		status = MemberStatus.WITHDRAWN;
	}

	public void requireActive() {
		if (status != MemberStatus.ACTIVE) {
			throw new IllegalStateException("탈퇴한 회원입니다.");
		}
	}
}
