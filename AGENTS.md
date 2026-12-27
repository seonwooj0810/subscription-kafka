# AGENTS.md

사용자가 Kafka를 배우려고 만드는 프로젝트다. 단계와 범위는 `README.md`에 있다.

- **Kafka 코드(2~4단계)는 사용자가 작성한다.** 요청받지 않으면 대신 짜지 않고, 막힌 곳 설명과 리뷰만 한다. 1단계(API 호출 + Outbox)는 Claude가 만들었다(2026-12-27 결정).
- **1단계의 약점은 일부러 남긴 것이다.** 재시도 5회 뒤 포기, 폴러 잠금 없음, 번호 변경 이력 중복. 먼저 고치지 않는다.
- 회사 서비스의 코드·업무 규칙을 가져오지 않는다. 공개할 레포다. 도메인은 일반 구독 계약이다.
- 다른 서비스의 DB를 직접 읽지 않는다. `scripts/experiment.py`만 예외다.
- README의 결과 표에는 직접 잰 건수만 적는다.

## 코딩

- 루트 패키지는 `com.subscription`이다. 그 아래에 `common`, 도메인 패키지(`auth`·`contract`·`payment`), 실행 클래스를 둔다. 도메인 패키지 아래는 `presentation`·`application`·`domain`·`infrastructure`다.
- `GlobalExceptionHandler`는 도메인 바깥의 `common`에 둔다. Request·Response는 그 계층의 `dto/in`(서비스로 들어오는 것)·`dto/out`(나가는 것)에 파일 하나씩 둔다(2026-12-27 결정).
- 학습용이라 응답 래퍼(`ApiResult`), `CustomException`, Swagger는 두지 않는다.
- 통합 테스트에서는 `outbox.poll-interval=1h`로 폴러를 멈추고 `sendPending()`을 직접 부른다.
