#!/usr/bin/env python3
"""세 서비스를 띄우고 계약·결제·번호 변경을 넣은 뒤, 유실과 중복을 DB에서 센다.

    python3 scripts/experiment.py                             # 정상 상황
    python3 scripts/experiment.py --down contract             # 계약 서비스를 끈 채 결제·번호 변경을 하고 다시 켠다
    python3 scripts/experiment.py --down payment              # 결제를 마친 뒤 결제 서비스를 끄고 번호를 바꾼다
    python3 scripts/experiment.py --fail 10 --withdraw 10     # 100명 중 10명은 결제 실패, 10명은 탈퇴

DB만 보고 세므로 API 호출을 Kafka로 바꾼 뒤에도 그대로 쓴다.
먼저 `docker compose up -d --wait`과 `./gradlew bootJar`를 실행한다.
"""
import argparse
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PORTS = {"auth": 8081, "payment": 8082, "contract": 8083}
NEW_PHONE = "010-1234-5678"


def sql(db, query):
    command = ["docker", "compose", "exec", "-T", "postgres", "psql", "-U", "subscription", "-d", db, "-At", "-F", "|", "-c", query]
    out = subprocess.run(command, cwd=ROOT, capture_output=True, text=True, check=True).stdout
    return [line.split("|") for line in out.splitlines()]


def count(db, query):
    return int(sql(db, query)[0][0])


def call(method, service, path, body=None):
    request = urllib.request.Request(
        f"http://localhost:{PORTS[service]}{path}", method=method,
        data=json.dumps(body).encode() if body else b"", headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=10) as response:
        return json.loads(response.read())


def is_up(port):
    try:
        urllib.request.urlopen(f"http://localhost:{port}/", timeout=1)
    except urllib.error.HTTPError:
        return True
    except OSError:
        return False
    return True


def start(name):
    jar = ROOT / f"{name}-service/build/libs/{name}-service-0.0.1-SNAPSHOT.jar"
    if not jar.exists():
        sys.exit(f"{jar.name}이 없습니다. ./gradlew bootJar 를 먼저 실행하세요.")
    with open(ROOT / f"{name}-service/build/experiment.log", "a") as log:
        return subprocess.Popen(["java", "-jar", str(jar)], stdout=log, stderr=log)


def wait_until(what, condition, timeout=40):
    end = time.time() + timeout
    while not condition():
        if time.time() > end:
            sys.exit(f"시간 초과: {what}")
        time.sleep(0.5)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--count", type=int, default=100, help="회원 수. 한 사람이 계약 하나를 만든다")
    parser.add_argument("--fail", type=int, default=0, help="결제가 실패할 회원 수")
    parser.add_argument("--withdraw", type=int, default=0, help="결제하지 않고 탈퇴할 회원 수")
    parser.add_argument("--down", choices=["contract", "payment"], help="도중에 끌 서비스")
    parser.add_argument("--down-seconds", type=int, default=10)
    args = parser.parse_args()
    paid = args.count - args.fail - args.withdraw
    if paid < 0:
        parser.error("--fail과 --withdraw의 합이 --count보다 큽니다.")

    if any(is_up(port) for port in PORTS.values()):
        sys.exit("8081~8083 포트를 이미 쓰고 있습니다. 띄워 둔 서비스를 먼저 끄세요.")

    apps = {name: start(name) for name in PORTS}
    try:
        wait_until("서비스 기동", lambda: all(is_up(port) for port in PORTS.values()))

        def subscribe(_):
            member_id = call("POST", "auth", "/api/v1/members", {"name": "시험", "phoneNumber": "010-0000-0000"})
            contract_id = call("POST", "contract", "/api/v1/contracts",
                {"memberId": member_id, "planName": "기본 구독", "amount": 10000})
            return member_id, contract_id

        def parallel(function, items):
            with ThreadPoolExecutor(10) as pool:
                return list(pool.map(function, items))

        subscribed = parallel(subscribe, range(args.count))
        contracts = ",".join(f"'{contract_id}'" for _, contract_id in subscribed)
        wait_until("결제 대기 생성", lambda: count("payment",
            f"select count(*) from payment where contract_id in ({contracts})") == args.count)

        staying, leaving = subscribed[:paid + args.fail], subscribed[paid + args.fail:]

        def pay_all():
            parallel(lambda item: call("POST", "payment",
                f"/api/v1/contracts/{item[1][1]}/payment/{'complete' if item[0] < paid else 'fail'}"), enumerate(staying))
            print(f"결제 {len(staying)}건을 처리했습니다. (성공 {paid}, 실패 {args.fail})")

        # 결제 서비스를 끄면 결제할 수 없으므로 먼저 결제한다
        if args.down == "payment":
            pay_all()
        if args.down:
            apps[args.down].terminate()
            apps[args.down].wait()
            print(f"{args.down} 서비스를 껐습니다.")
        if args.down != "payment":
            pay_all()
        parallel(lambda item: call("PATCH", "auth", f"/api/v1/members/{item[0]}", {"phoneNumber": NEW_PHONE}), staying)
        parallel(lambda item: call("DELETE", "auth", f"/api/v1/members/{item[0]}"), leaving)
        print(f"회원 {len(staying)}명의 번호를 바꾸고 {len(leaving)}명을 탈퇴시켰습니다.")

        if args.down:
            time.sleep(args.down_seconds)
            apps[args.down] = start(args.down)
            wait_until("재기동", lambda: is_up(PORTS[args.down]))
            print(f"{args.down} 서비스를 {args.down_seconds}초 만에 다시 켰습니다.")

        def snapshot():
            contract = sql("contract", f"""select count(*) filter (where status = 'ACTIVE'), count(*) filter (where status = 'CANCELLED'),
                count(*) filter (where contractor_phone_number = '{NEW_PHONE}') from contract where id in ({contracts})""")
            history = sql("contract", f"""select count(*), count(distinct contract_id)
                from phone_number_history where contract_id in ({contracts})""")
            payment = sql("payment", f"""select count(*) filter (where payer_phone_number = '{NEW_PHONE}'),
                count(*) filter (where status = 'CANCELLED') from payment where contract_id in ({contracts})""")
            return [int(value) for row in contract + history + payment for value in row]

        # 5초 동안 변화가 없으면 처리가 끝난 것으로 본다
        last, since, end = snapshot(), time.time(), time.time() + 40
        while time.time() - since < 5:
            if time.time() > end:
                print("주의: 40초가 지나도 처리가 끝나지 않아 지금까지의 건수를 셉니다.")
                break
            time.sleep(1)
            now = snapshot()
            if now != last:
                last, since = now, time.time()

        active, cancelled, contract_phone, history, history_unique, payment_phone, payment_cancelled = last
        to_cancel = args.fail + args.withdraw
        print("\n[결제 → 계약]")
        print(f"  계약 시작: 필요 {paid}, 유실 {paid - active}")
        if to_cancel:
            print(f"  계약 취소(결제 실패·탈퇴): 필요 {to_cancel}, 유실 {to_cancel - cancelled}")
        print("[회원 → 계약·결제]")
        print(f"  계약자 번호 변경: 필요 {len(staying)}, 유실 {len(staying) - contract_phone}, 이력 중복 {history - history_unique}")
        print(f"  영수증 번호 변경: 필요 {len(staying)}, 유실 {len(staying) - payment_phone}")
        if args.withdraw:
            print(f"  결제 대기 취소(탈퇴): 필요 {args.withdraw}, 유실 {args.withdraw - payment_cancelled}")
    finally:
        for process in apps.values():
            process.terminate()
        for process in apps.values():
            process.wait()


if __name__ == "__main__":
    main()
