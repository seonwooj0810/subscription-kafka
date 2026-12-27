package com.subscription.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

/** 결제 서비스가 보내는 토픽. 앱이 뜰 때 Spring Boot의 KafkaAdmin이 없는 토픽만 만든다. */
@Configuration
public class KafkaTopicConfig {

	public static final String PAYMENT_COMPLETED = "payment-completed";
	public static final String PAYMENT_FAILED = "payment-failed";

	/** 받는 쪽이 끝내 처리하지 못한 메시지를 모으는 토픽. Spring Kafka의 기본 이름을 따른다. */
	private static final String DLT_SUFFIX = "-dlt";

	@Bean
	public KafkaAdmin.NewTopics topics() {
		return new KafkaAdmin.NewTopics(
			createTopic(PAYMENT_COMPLETED),
			createTopic(PAYMENT_COMPLETED + DLT_SUFFIX),
			createTopic(PAYMENT_FAILED),
			createTopic(PAYMENT_FAILED + DLT_SUFFIX)
		);
	}

	/** 로컬 브로커가 1대라 복제본은 1개다. 파티션은 컨슈머 수를 바꿔 볼 수 있게 3개로 둔다. */
	private NewTopic createTopic(String name) {
		return TopicBuilder.name(name)
			.partitions(3)
			.replicas(1)
			.build();
	}
}
