package com.subscription.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.web.server.ResponseStatusException;

/** 처리하지 못한 메시지를 실패 토픽(-dlt)으로 보내, 뒤의 메시지가 막히지 않게 한다. */
@Configuration
public class KafkaErrorConfig {

	private static final long RETRY_INTERVAL_MS = 1000;
	private static final long MAX_RETRIES = 4;

	@Bean
	public DefaultErrorHandler errorHandler(
		KafkaTemplate<String, Object> kafkaTemplate,
		ProducerFactory<String, Object> producerFactory
	) {
		// JSON으로 읽지 못한 메시지는 받은 바이트 그대로 보낸다
		Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
		templates.put(byte[].class, new KafkaTemplate<>(
			producerFactory,
			Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class)
		));
		templates.put(Object.class, kafkaTemplate);

		DefaultErrorHandler errorHandler = new DefaultErrorHandler(
			new DeadLetterPublishingRecoverer(templates),
			new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRIES)
		);
		// 다시 해도 결과가 같은 업무 오류(취소된 계약, 없는 계약)는 바로 실패 토픽으로 보낸다
		errorHandler.addNotRetryableExceptions(IllegalStateException.class, ResponseStatusException.class);
		return errorHandler;
	}
}
