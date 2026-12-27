# subscription-kafka

> 최종 수정: 2026-12-27

회원·계약·결제 서비스가 서로 알리는 방식을 **API 호출에서 Kafka로 바꾸고, 유실·중복을 건수로 비교**하는 학습 프로젝트.

| 모듈 | 포트 | 하는 일 |
|---|---|---|
| `auth-service` | 8081 | 회원 가입, 번호 변경, 탈퇴 |
| `payment-service` | 8082 | 결제 대기를 만들고, 완료·실패를 알린다 |
| `contract-service` | 8083 | 구독 계약을 만들고, 결제 결과에 따라 시작하거나 취소한다 |

Java 21 · Spring Boot 4.2.1 · PostgreSQL 18 (`localhost:25432`, 서비스마다 DB 분리) · Kafka 4.3.2 (`localhost:9092`)

## 이벤트

| 이벤트 | 보내는 곳 | 받는 곳 |
|---|---|---|
| `CONTRACT_CREATED` | contract | payment: 결제 대기 생성 |
| `PAYMENT_COMPLETED` | payment | contract: 계약 시작 |
| `PAYMENT_FAILED` | payment | contract: 계약 취소 |
| `MEMBER_PHONE_CHANGED` | auth | contract: 계약자 번호 변경, payment: 영수증 번호 변경 |
| `MEMBER_WITHDRAWN` | auth | contract: 계약 취소, payment: 결제 대기 취소 |

Outbox에 저장한 이벤트를 1초마다 읽어 Kafka로 보낸다(`OutboxPoller` → `EventSender`). 토픽 이름은 이벤트 이름의 kebab-case다. 예: `payment-completed`. 받는 서비스는 서비스 이름과 같은 컨슈머 그룹으로 읽고, 끝내 처리하지 못한 메시지는 `<토픽>-dlt`로 옮긴다.

계약을 만들 때 회원 정보를 조회하는 것은 바로 답이 필요하므로 끝까지 API로 둔다.

## 실행

```bash
docker compose up -d --wait
./gradlew bootJar

python3 scripts/experiment.py                          # 서비스를 띄우고 100명을 처리한 뒤 유실·중복을 센다
python3 scripts/experiment.py --down contract          # 계약 서비스를 끈 채 결제·번호 변경을 하고 다시 켠다
python3 scripts/experiment.py --down payment           # 결제 서비스를 끈 채 번호를 바꾸고 다시 켠다
python3 scripts/experiment.py --fail 10 --withdraw 10  # 10명은 결제 실패, 10명은 탈퇴

python3 scripts/failures.py                            # 4단계 시험 5가지의 사용법을 본다

docker compose down -v                                 # DB와 Kafka를 모두 비운다
```

## 단계

단계별로 할 일과 확인할 질문은 [LEARNING.md](./LEARNING.md)에 있다.

1. ~~API 호출 + Outbox로 전체 흐름을 만든다.~~
2. ~~`PAYMENT_COMPLETED`만 Kafka로 바꾸고 유실을 비교한다.~~
3. ~~`MEMBER_PHONE_CHANGED`를 바꾼다. 받는 곳이 둘이라 컨슈머 그룹을 나눈다. 이어서 나머지 이벤트도 바꾼다.~~
4. ~~중복, 순서 뒤바뀜, 처리 중 강제 종료, 처리할 수 없는 메시지를 시험하고 고친다.~~

로그인, 화면, 게이트웨이, 쿠버네티스, 실제 결제 연동은 만들지 않는다.

## 결과

회원 100명 기준. 서비스는 10초 동안 껐다가 다시 켰다.

| 시험 | 항목 | API 호출 | Kafka |
|---|---|---|---|
| 정상 (결제 실패 10, 탈퇴 10) | 유실 | 0건 | 0건 |
| `contract` 중단 | 계약 시작 유실 | 100건 | 0건 |
| | 영수증 번호 변경 유실(`payment`는 정상) | 100건 | 0건 |
| `payment` 중단 | 영수증 번호 변경 유실 | 100건 | 0건 |
| | 계약자 번호 이력 중복 | 400건 | 0건 |

4단계는 `scripts/failures.py`로 쟀다.

| 시험 | 항목 | 고치기 전 | 고친 뒤 | 막은 방법 |
|---|---|---|---|---|
| 같은 메시지를 두 번 보냄 | 이력 (필요 100줄) | 200줄 | 100줄 | 이벤트 ID를 이력과 함께 저장 |
| 처리 도중 `kill -9` | 이력 (필요 2,000줄) | 2,134줄 | 2,000줄 | 위와 같음 |
| 번호를 연달아 두 번 바꿈 | 옛 번호로 남은 회원 (100명) | 33명 (키 없음) | 0명 (키 있음) | 메시지 키 `memberId` |
| JSON이 아닌 메시지 1건 | 막힌 메시지 (뒤의 100건) | 100건 | 0건 | 실패 토픽 `-dlt` |
| `payment-service` 2개 실행 | 보낸 메시지 (필요 500건) | 1,000건 | 500건 | `FOR UPDATE SKIP LOCKED` |
