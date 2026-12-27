package com.subscription.auth.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.subscription.auth.domain.Member;

import jakarta.persistence.LockModeType;

public interface MemberRepository extends JpaRepository<Member, UUID> {

	/** 같은 회원의 번호 변경과 탈퇴가 동시에 처리되는 것을 막는다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Member> findForUpdateById(UUID id);
}
