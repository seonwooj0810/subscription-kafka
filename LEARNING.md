# 학습 방식

> 작성: 2026-12-27 18:02

동작하는 서비스를 **먼저 망가뜨려 숫자로 확인하고, Kafka로 고친 뒤 같은 시험을 다시** 한다. 서비스 구성과 실행 방법은 [README.md](./README.md)에 있다.

## 매 단계 반복할 순서

1. 브랜치를 만든다. 예: `git switch -c feat/kafka-payment-completed`
2. 고치기 전에 시험을 돌려 건수를 본다.
3. 결과를 예상해서 적는다. "유실이 0건이 될 것이다. 왜냐하면 …"
4. 이벤트 하나만 고친다.
5. 같은 시험을 다시 돌리고, 예상과 다르면 이유를 찾는다.
6. README 결과 표에 직접 잰 건수를 적고 커밋한다.

Kafka 코드는 직접 쓴다. 막히면 30분까지 공식 문서와 로그를 보고, 그다음 AI에게 **답이 아니라 원인**을 묻는다. 다 쓴 코드는 리뷰를 받는다.

## 1단계. API 호출의 한계 보기 (완료)

```bash
python3 scripts/experiment.py --down contract
python3 scripts/experiment.py --down payment
```

- [ ] `OutboxPoller`와 `EventSender`를 읽고, 유실 100건과 중복 400건이 왜 나오는지 말로 설명한다.

## 2단계. `PAYMENT_COMPLETED`를 Kafka로

보내는 곳과 받는 곳이 하나씩이라 가장 단순하다.

- [x] 토픽을 만든다(`NewTopic` 빈, `TopicBuilder`).
- [x] `payment-service`의 `EventSender`가 API 대신 `KafkaTemplate`으로 보낸다. 메시지 키는 `contractId`다.
- [x] **전송 성공을 확인한 뒤에만** Outbox가 `PROCESSED`가 되게 한다. `send()`는 결과를 기다리지 않고 돌아온다.
- [x] `contract-service`에 `@KafkaListener`를 만들어 `activateContract()`를 부른다.
- [x] `--down contract`로 계약 시작 유실이 0건이 되는지 본다.

설명할 수 있어야 하는 것
- Kafka를 써도 Outbox가 필요한 이유
- contract가 꺼져 있던 동안 메시지는 어디에 있었나
- 오프셋은 언제 커밋되나
- 새 컨슈머 그룹에서 `auto-offset-reset`이 `latest`면 무엇을 놓치나

## 3단계. `MEMBER_PHONE_CHANGED`와 나머지 이벤트

받는 곳이 둘이다. Kafka의 장점이 여기서 드러난다.

- [x] `auth-service`는 메시지를 한 번만 보낸다. 받는 서비스를 알지 못하게 한다.
- [x] `contract`와 `payment`가 **서로 다른 컨슈머 그룹**으로 받는다. 일부러 같은 그룹으로 두고 어떻게 되는지도 본다.
- [x] `--down contract`에서 영수증 번호 변경 유실이 0건인지 본다.
- [x] `--down payment`에서 이력 중복이 0건인지 본다.
- [x] 나머지 이벤트를 하나씩 바꾸고, 쓰지 않게 된 `/internal/**` API를 지운다.

설명할 수 있어야 하는 것
- 한쪽 서비스가 멈춰도 다른 쪽이 영향을 받지 않는 이유
- 파티션 수와 컨슈머 수의 관계
- 계약 생성 때의 회원 조회를 API로 남긴 이유

## 4단계. 일부러 망가뜨리기

각 항목은 **재현 → 건수 확인 → 수정 → 다시 확인** 순서로 한다. 시험은 `scripts/failures.py`에 있고 결과는 README에 있다. (2026-12-27 완료)

| 시험 | 만드는 방법 | 볼 것 |
|---|---|---|
| 중복 | 같은 `MEMBER_PHONE_CHANGED` 메시지를 두 번 보낸다 | 번호 이력이 두 줄 생기나. 이벤트 ID로 거른다 |
| 처리 중 강제 종료 | 컨슈머가 DB에 저장한 직후 `kill -9` 한다 | 다시 켰을 때 같은 메시지를 또 처리하나 |
| 순서 뒤바뀜 | 한 회원의 번호를 연달아 두 번 바꾼다. 키를 뺐을 때와 넣었을 때를 비교한다 | 마지막 번호가 남나 |
| 처리할 수 없는 메시지 | 콘솔에서 JSON이 아닌 값을 보낸다 | 뒤의 메시지가 막히나. 실패 토픽(DLT)으로 보낸다 |
| 서비스 2개 실행 | `payment-service`를 포트만 바꿔 하나 더 띄운다 | 폴러가 같은 이벤트를 두 번 보내나. `SKIP LOCKED`로 막는다 |

설명할 수 있어야 하는 것
- "최소 한 번 전달"에서 중복을 막는 책임이 받는 쪽에 있는 이유
- 이벤트 ID 저장과 업무 데이터 저장을 같은 트랜잭션에 넣는 이유
- 재시도할 오류와 바로 DLT로 보낼 오류의 차이

## 끝나는 기준

- [x] README 결과 표의 Kafka 칸이 모두 찼다.
- [ ] 각 단계의 질문에 문서를 보지 않고 답할 수 있다.
- [ ] **이 규모에서 Kafka가 필요한지**, 필요 없다면 무엇으로 충분한지 말할 수 있다.

Kafka Streams, Schema Registry, 브로커 여러 대, 쿠버네티스 배포는 하지 않는다.

## 자주 쓰는 명령

```bash
# 토픽 목록
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# 메시지를 처음부터 보기
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic <토픽> --from-beginning

# 메시지 직접 보내기
docker compose exec kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic <토픽>

# 컨슈머 그룹이 어디까지 읽었는지(LAG) 보기
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --all-groups
```

## 공식 문서

| 단계 | 문서 |
|---|---|
| 2 | [Spring Boot Kafka 설정](https://docs.spring.io/spring-boot/reference/messaging/kafka.html) · [토픽 만들기](https://docs.spring.io/spring-kafka/reference/kafka/configuring-topics.html) · [메시지 보내기](https://docs.spring.io/spring-kafka/reference/kafka/sending-messages.html) |
| 2~3 | [`@KafkaListener`](https://docs.spring.io/spring-kafka/reference/kafka/receiving-messages/listener-annotation.html) · [JSON 변환](https://docs.spring.io/spring-kafka/reference/kafka/serdes.html) |
| 4 | [오류 처리와 DLT](https://docs.spring.io/spring-kafka/reference/kafka/annotation-error-handling.html) · [전달 보장](https://kafka.apache.org/documentation/#semantics) |

Spring Boot 4는 Jackson 3을 쓴다. 예제의 `JsonSerializer` 대신 `JacksonJsonSerializer`·`JacksonJsonDeserializer`를 쓴다.
