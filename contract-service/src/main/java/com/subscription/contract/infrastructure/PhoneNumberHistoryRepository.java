package com.subscription.contract.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.subscription.contract.domain.PhoneNumberHistory;

public interface PhoneNumberHistoryRepository extends JpaRepository<PhoneNumberHistory, UUID> {
}
