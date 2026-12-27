package com.subscription.contract.presentation;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	/** 지금 상태에서 할 수 없는 요청. */
	@ExceptionHandler(IllegalStateException.class)
	public ProblemDetail handleIllegalState(IllegalStateException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
	}

	/** 다른 서비스가 4xx로 거절하면 상태 코드를 그대로 전달한다. */
	@ExceptionHandler(HttpClientErrorException.class)
	public ProblemDetail handleClientError(HttpClientErrorException e) {
		return ProblemDetail.forStatus(e.getStatusCode());
	}
}
