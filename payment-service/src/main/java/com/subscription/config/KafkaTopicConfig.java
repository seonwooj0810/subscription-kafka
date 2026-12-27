package com.subscription.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** 결제 서비스가 보내는 토픽. 앱이 뜰 때 Spring Boot의 KafkaAdmin이 없는 토픽만 만든다. */
@Configuration
public class KafkaTopicConfig {

	public static final String PAYMENT_COMPLETED = "payment-completed";
	public static final String PAYMENT_FAILED = "payment-failed";

	@Bean
	public NewTopic paymentCompletedTopic() {
		return createTopic(PAYMENT_COMPLETED);
	}

	@Bean
	public NewTopic paymentFailedTopic() {
		return createTopic(PAYMENT_FAILED);
	}

	/** 로컬 브로커가 1대라 복제본은 1개다. 파티션은 컨슈머 수를 바꿔 볼 수 있게 3개로 둔다. */
	private NewTopic createTopic(String name) {
		return TopicBuilder.name(name)
			.partitions(3)
			.replicas(1)
			.build();
	}
}
