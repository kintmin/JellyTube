"""유튜브 추출 확인의 결과 XML 을 읽어 알림 메일의 제목과 본문을 낸다.

쓰는 법: python3 youtube-live-check-report.py <실행 링크> [결과 XML ...]
알릴 것이 없으면(모두 통과) 아무것도 내지 않는다. 있으면 첫 줄이 제목, 나머지가 본문이다.
이 확인에서 건너뜀(skipped)은 봇 확인·429 에 걸린 판정 불가뿐이다 — 켜지 않으면 건너뛰는 조건은 CI 가 켜고 돈다.
"""
import sys
import xml.etree.ElementTree as ET


def first_line(text):
    return (text or "").strip().splitlines()[0] if (text or "").strip() else ""


def main():
    run_url, paths = sys.argv[1], sys.argv[2:]
    failed, inconclusive, passed = [], [], []
    for path in paths:
        for case in ET.parse(path).getroot().iter("testcase"):
            name = case.get("name")
            problem = case.find("failure")
            if problem is None:
                problem = case.find("error")
            skipped = case.find("skipped")
            if problem is not None:
                failed.append(f"- {name}: {first_line(problem.get('message'))}")
            elif skipped is not None:
                reason = first_line(skipped.get("message")).removeprefix("org.junit.AssumptionViolatedException: ")
                inconclusive.append(f"- {name}: {reason}")
            else:
                passed.append(f"- {name}")

    if not paths:
        print("[JellyTube] 유튜브 추출 확인 실패")
        print("❌ 테스트 결과가 없습니다. 테스트 전에 빌드가 실패했거나, 시간 초과·취소로 끝나기 전에 결과를 남기지 못했습니다.")
        print(run_url)
        return
    if not failed and not inconclusive:
        return

    print(f"[JellyTube] 유튜브 추출 확인 {'실패' if failed else '판정 불가'}")
    if failed:
        print("❌ 실패 — 유튜브가 바뀌었을 수 있습니다. 앱의 추출기를 고쳐야 할 수 있습니다.")
        print("\n".join(failed))
    if inconclusive:
        print("⚠️ 판정 불가 — CI 의 IP 가 유튜브 봇 확인이나 요청 제한(429)에 걸려 확인하지 못했습니다. 사용자 기기와는 무관합니다.")
        print("\n".join(inconclusive))
    if passed:
        print("✅ 통과")
        print("\n".join(passed))
    print(run_url)


main()
