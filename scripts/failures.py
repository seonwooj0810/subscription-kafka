#!/usr/bin/env python3
"""4단계 시험. 일부러 망가뜨리고 결과를 DB와 토픽에서 센다.

    python3 scripts/failures.py duplicate   # 같은 번호 변경 메시지를 두 번 보낸다
    python3 scripts/failures.py crash       # 메시지를 처리하는 도중에 계약 서비스를 kill -9 한다
    python3 scripts/failures.py order       # 번호를 연달아 두 번 바꾼다. 키가 없을 때와 있을 때를 비교한다
    python3 scripts/failures.py poison      # JSON이 아닌 메시지를 먼저 보내고, 뒤의 메시지가 막히는지 본다
    python3 scripts/failures.py two         # 결제 서비스를 2개 띄우고, 같은 이벤트를 두 번 보내는지 본다

먼저 `docker compose up -d --wait`과 `./gradlew bootJar`를 실행한다. 서비스는 필요한 것만 직접 띄운다.
"""
import json
import subprocess
import sys
import time
import uuid

from experiment import PORTS, ROOT, count, is_up, sql, wait_until

OLD, NEW = "010-1111-1111", "010-2222-2222"
TOPIC = "member-phone-changed"
apps = []


def start(name, port=None):
    port = port or PORTS[name]
    if is_up(port):
        sys.exit(f"{port} 포트를 이미 쓰고 있습니다. 띄워 둔 서비스를 먼저 끄세요.")
    jar = ROOT / f"{name}-service/build/libs/{name}-service-0.0.1-SNAPSHOT.jar"
    with open(ROOT / f"{name}-service/build/failures-{port}.log", "w") as log:
        app = subprocess.Popen(["java", "-jar", str(jar), f"--server.port={port}"], stdout=log, stderr=log)
    apps.append(app)
    return app, lambda: is_up(port)


def kafka(script, *args, stdin=None):
    command = ["docker", "compose", "exec", "-T", "kafka", f"/opt/kafka/bin/{script}", "--bootstrap-server", "localhost:9092", *args]
    return subprocess.run(command, cwd=ROOT, input=stdin, capture_output=True, text=True, check=True).stdout


def send(records, *args):
    """records: (키, 값) 목록. 적힌 순서대로 보낸다."""
    kafka("kafka-console-producer.sh", "--topic", TOPIC, "--reader-property", "parse.key=true", *args,
        stdin="".join(f"{key}\t{value}\n" for key, value in records))


def topic_size(topic):
    lines = kafka("kafka-get-offsets.sh", "--topic", topic).split()
    return sum(int(line.rsplit(":", 1)[1]) for line in lines)


def changed(member, phone=NEW):
    return member, json.dumps({"eventId": str(uuid.uuid4()), "memberId": member, "phoneNumber": phone})


def create_contracts(number):
    """회원 서비스를 거치지 않고 계약만 만든다. 회원 ID 목록을 돌려준다."""
    members = [str(uuid.uuid4()) for _ in range(number)]
    rows = ",".join(f"(gen_random_uuid(), '{member}', '{OLD}', '시험', 10000, 'PENDING', now())" for member in members)
    sql("contract", f"insert into contract (id, member_id, contractor_phone_number, plan_name, amount, status, created_at) values {rows}")
    return members


def among(members):
    return "member_id in (" + ",".join(f"'{member}'" for member in members) + ")"


def history(members):
    return count("contract", f"select count(*) from phone_number_history where contract_id in (select id from contract where {among(members)})")


def settle(read, quiet=4, timeout=40):
    """값이 quiet초 동안 그대로면 처리가 끝난 것으로 본다."""
    last, since, end = read(), time.time(), time.time() + timeout
    while time.time() - since < quiet and time.time() < end:
        time.sleep(0.5)
        now = read()
        if now != last:
            last, since = now, time.time()
    return last


def duplicate():
    members = create_contracts(100)
    messages = [changed(member) for member in members]
    _, ready = start("contract")
    wait_until("기동", ready)
    send(messages + messages)
    wait_until("처리 시작", lambda: history(members) > 0)
    print(f"같은 메시지를 두 번 보냄: 이력 필요 100줄, 실제 {settle(lambda: history(members))}줄")


def crash():
    members = create_contracts(1)
    send([changed(members[0]) for _ in range(2000)])
    app, _ = start("contract")
    wait_until("처리 시작", lambda: history(members) > 0)
    app.kill()
    app.wait()
    done = history(members)
    print(f"처리 도중 kill -9: 그때까지 이력 {done}줄")
    start("contract")
    # Kafka는 죽은 컨슈머를 45초(session.timeout.ms) 뒤에야 그룹에서 빼고 파티션을 넘긴다
    wait_until("다시 처리 시작", lambda: history(members) > done, timeout=80)
    print(f"다시 켠 뒤: 이력 필요 2000줄, 실제 {settle(lambda: history(members))}줄")


def order():
    cases = {"키 없음": ["--producer-property", "partitioner.class=org.apache.kafka.clients.producer.RoundRobinPartitioner"], "키 있음": []}
    members = {}
    for name, args in cases.items():
        members[name] = create_contracts(100)
        send([changed(m, "010-0000-0001") for m in members[name]] + [changed(m) for m in members[name]], *args)
    _, ready = start("contract")
    wait_until("기동", ready)
    for name in cases:
        settle(lambda: history(members[name]))
        wrong = count("contract", f"select count(*) from contract where {among(members[name])} and contractor_phone_number <> '{NEW}'")
        print(f"{name}: 100명 중 마지막 번호가 아닌 회원 {wrong}명")


def poison():
    failed = topic_size(TOPIC + "-dlt")
    members = create_contracts(100)
    _, ready = start("contract")
    wait_until("기동", ready)
    send([(str(uuid.uuid4()), "JSON이 아님")])
    time.sleep(2)
    send([changed(member) for member in members])
    done = settle(lambda: history(members), quiet=8)
    print(f"잘못된 메시지 1건 뒤에 보낸 100건: 처리 {done}건, 막힘 {100 - done}건")
    print(f"실패 토픽으로 옮긴 메시지: {topic_size(TOPIC + '-dlt') - failed}건")


def two():
    ready = [start("payment", port)[1] for port in (8082, 8092)]
    wait_until("기동", lambda: all(check() for check in ready))
    before = topic_size("payment-completed")
    members = create_contracts(500)
    contracts = [row[0] for row in sql("contract", f"select id from contract where {among(members)}")]
    rows = ",".join(f"(gen_random_uuid(), 'PAYMENT_COMPLETED', '{contract}', 'PENDING', 0, now())" for contract in contracts)
    sql("payment", f"insert into outbox_event (id, type, contract_id, status, retry_count, created_at) values {rows}")
    print(f"서비스 2개가 보낸 결제 완료: 필요 500건, 실제 {settle(lambda: topic_size('payment-completed') - before, quiet=6)}건")


if __name__ == "__main__":
    tests = {test.__name__: test for test in (duplicate, crash, order, poison, two)}
    if len(sys.argv) != 2 or sys.argv[1] not in tests:
        sys.exit(__doc__)
    try:
        tests[sys.argv[1]]()
    finally:
        for app in apps:
            if app.poll() is None:
                app.terminate()
        for app in apps:
            app.wait()
