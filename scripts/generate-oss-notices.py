#!/usr/bin/env python3
"""앱에 실리는 오픈소스 구성요소의 고지 페이지(마크다운)를 만든다.

배포 레포의 LICENSES.md 로 올린다. 앱의 "오픈소스 라이선스" 항목이 그 페이지를 연다.
    python scripts/generate-oss-notices.py <출력 경로>
"""
import json
import os
import subprocess
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# 앱 모듈마다 실리는 Gradle 의존성. Android 는 출시 변형, iOS 는 모든 대상을 모은다.
GRADLE_EXPORTS = {
    "Android": (":android:app:exportLibraryDefinitionsRelease", "android/app"),
    "iOS": (":ios:shared:exportLibraryDefinitions", "ios/shared"),
    "Desktop": (":desktop:exportLibraryDefinitions", "desktop"),
}

# 앱에 링크되는 Rust 라이브러리와 그 빌드 대상.
RUST_CRATES = {
    "shared/presentation/native/effect/Cargo.toml": "Listening mode effect renderer",
    "shared/data/native/pitch/Cargo.toml": "Karaoke pitch engine",
}
RUST_TARGETS = ["aarch64-linux-android", "armv7-linux-androideabi", "aarch64-apple-ios"]

# OR 로 고를 수 있으면 이 순서로 하나만 고른다. 실어야 할 전문이 줄어든다.
PREFERRED = ["MIT", "Apache-2.0", "BSD-3-Clause", "BSD-2-Clause", "ISC", "Zlib"]

# Gradle 이나 Cargo 가 모르는, 직접 빌드하거나 받아 싣는 것.
NATIVE = [
    {
        "name": "Mozilla translations (inference)",
        "where": "Lyrics translation engine (Android)",
        "license": "MPL-2.0",
        "note": "Built from unmodified source. The source is available at "
        "[commit 69c16b73](https://github.com/mozilla/translations/tree/69c16b73f5e907466799d79e14b8df2241479c41/inference).",
    },
    {"name": "Marian", "where": "Inside the translation engine", "license": "MIT",
     "note": "Copyright (c) 2016 Marcin Junczys-Dowmunt, the University of Edinburgh, Adam Mickiewicz University"},
    {"name": "SentencePiece", "where": "Inside the translation engine", "license": "Apache-2.0", "note": "Copyright Google Inc."},
    {"name": "ssplit-cpp", "where": "Inside the translation engine", "license": "Apache-2.0", "note": "Copyright 2019 University of Edinburgh"},
    {"name": "PCRE2", "where": "Inside the translation engine", "license": "BSD-3-Clause",
     "note": "Copyright (c) 1997-2021 University of Cambridge, Copyright (c) 2009-2021 Zoltan Herczeg"},
    {"name": "ruy", "where": "Inside the translation engine", "license": "Apache-2.0", "note": "Copyright Google LLC"},
    {"name": "cpuinfo", "where": "Inside the translation engine", "license": "BSD-2-Clause",
     "note": "Copyright (c) 2019 Google LLC, Copyright (c) 2017-2018 Facebook Inc., Copyright (C) 2012-2017 Georgia Institute of Technology, Copyright (C) 2010-2012 Marat Dukhan"},
    {"name": "simd_utils", "where": "Inside the translation engine", "license": "BSD-2-Clause", "note": "Copyright (c) 2019, JishinMaster"},
    {
        "name": "ONNX Runtime 1.30.0",
        "where": "Karaoke pitch detection",
        "license": "MIT",
        "note": "Copyright (c) Microsoft Corporation. Notices for its bundled components are in "
        "[ThirdPartyNotices](https://github.com/microsoft/onnxruntime/blob/v1.30.0/ThirdPartyNotices.txt).",
    },
    {
        "name": "RMVPE pitch estimation model",
        "where": "Karaoke pitch detection",
        "license": "MIT, Apache-2.0",
        "note": "Weights: rmvpe.pt by RVC-Project (MIT). Architecture: RMVPE (Apache-2.0). "
        "Converted to ORT format and quantized to int8.",
    },
    {"name": "IPADIC", "where": "Japanese lyrics readings", "license": "IPADIC", "note": "See the full text below."},
    {"name": "Sentry Cocoa", "where": "Crash reporting (iOS)", "license": "MIT", "note": "Copyright (c) 2015 Sentry"},
]


def run(cmd):
    return subprocess.run(cmd, cwd=ROOT, check=True, capture_output=True, text=True, encoding="utf-8").stdout


def gradle_libraries():
    gradlew = "gradlew.bat" if os.name == "nt" else "./gradlew"
    tasks = [task for task, _ in GRADLE_EXPORTS.values()]
    subprocess.run([str(ROOT / gradlew), *tasks, "--quiet"], cwd=ROOT, check=True, shell=os.name == "nt")
    libraries, licenses = {}, {}
    for platform, (_, module) in GRADLE_EXPORTS.items():
        path = ROOT / module / "build/generated/aboutLibraries/aboutlibraries.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        licenses.update(data["licenses"])
        for lib in data["libraries"]:
            entry = libraries.setdefault(lib["uniqueId"], {**lib, "platforms": [], "versions": set()})
            entry["platforms"].append(platform)
            entry["versions"].add(lib.get("artifactVersion") or "")
    return libraries, licenses


def rust_crates():
    crates = {}
    for manifest, purpose in RUST_CRATES.items():
        for target in RUST_TARGETS:
            meta = json.loads(run(["cargo", "metadata", "--format-version", "1", "--locked",
                                   "--filter-platform", target, "--manifest-path", manifest]))
            packages = {p["id"]: p for p in meta["packages"]}
            nodes = {n["id"]: n for n in meta["resolve"]["nodes"]}
            root = meta["resolve"]["root"]
            seen, stack = set(), [root]
            while stack:
                node = stack.pop()
                if node in seen:
                    continue
                seen.add(node)
                for dep in nodes[node]["deps"]:
                    package = packages[dep["pkg"]]
                    # 빌드 때만 쓰는 것(build-dependencies, proc-macro)은 앱에 실리지 않는다.
                    is_normal = any(kind["kind"] is None for kind in dep["dep_kinds"])
                    is_macro = any("proc-macro" in t["kind"] for t in package["targets"])
                    if is_normal and not is_macro:
                        stack.append(dep["pkg"])
            seen.discard(root)
            for node in seen:
                p = packages[node]
                entry = crates.setdefault((p["name"], p["version"]), {**p, "purposes": set()})
                entry["purposes"].add(purpose)
    return crates


def choose(expression):
    """SPDX 식에서 실제로 따를 라이선스들을 고른다. AND 는 모두, OR 는 하나."""
    expression = expression.replace("/", " OR ")
    chosen = []
    for part in expression.split(" AND "):
        options = [o.strip(" ()") for o in part.split(" OR ")]
        chosen.append(next((p for p in PREFERRED if p in options), options[0]))
    return chosen


def spdx_text(spdx_id):
    url = f"https://raw.githubusercontent.com/spdx/license-list-data/main/text/{spdx_id}.txt"
    with urllib.request.urlopen(url) as response:
        return response.read().decode("utf-8")


def cell(text):
    return str(text).replace("|", "\\|").replace("\n", " ")


def main(output):
    libraries, gradle_licenses = gradle_libraries()
    crates = rust_crates()

    texts = {}
    out = [
        "# Open Source Licenses",
        "",
        "Open source components included in the JellyTube app (Android, iOS) and JellyTube File Share (Windows, macOS), and their licenses.",
        "",
        "## Engines and Data",
        "",
        "| Name | Used for | License | Notice |",
        "|---|---|---|---|",
    ]
    for item in NATIVE:
        out.append(f"| {item['name']} | {item['where']} | {item['license']} | {item['note']} |")
        for spdx_id in item["license"].split(", "):
            if spdx_id not in ("IPADIC", "MPL-2.0"):
                texts.setdefault(spdx_id, None)

    out += ["", "## Kotlin and Java Libraries", "",
            "| Name | Version | License | Copyright holders | Included in |", "|---|---|---|---|---|"]
    for unique_id, lib in sorted(libraries.items(), key=lambda kv: kv[1]["name"].lower()):
        names = []
        for key in lib.get("licenses", []):
            license_ = gradle_licenses[key]
            spdx_id = license_.get("spdxId")
            # Google 의 SDK 약관처럼 전문이 없는 것은 약관 주소로 잇는다.
            if spdx_id and license_.get("content"):
                names.append(spdx_id)
                texts[spdx_id] = texts.get(spdx_id) or license_["content"]
            else:
                names.append(f"[{license_['name']}]({license_['url']})" if license_.get("url") else license_["name"])
        owners = ", ".join(d["name"] for d in lib.get("developers", []) if d.get("name"))
        owners = owners or (lib.get("organization") or {}).get("name", "")
        name = f"[{lib['name']}]({lib['website']})" if lib.get("website") else lib["name"]
        version = ", ".join(sorted(v for v in lib["versions"] if v))
        out.append(f"| {cell(name)}<br>`{unique_id}` | {version} | {', '.join(names)} | {cell(owners)} "
                   f"| {', '.join(lib['platforms'])} |")

    out += ["", "## Rust Libraries", "",
            "| Name | Version | License | Copyright holders | Used for |", "|---|---|---|---|---|"]
    for (name, version), crate in sorted(crates.items()):
        chosen = choose(crate["license"])
        for spdx_id in chosen:
            texts.setdefault(spdx_id, None)
        link = f"[{name}]({crate['repository']})" if crate.get("repository") else name
        owners = ", ".join(a.split("<")[0].strip() for a in crate["authors"])
        out.append(f"| {link} | {version} | {' AND '.join(chosen)} | {cell(owners)} "
                   f"| {', '.join(sorted(crate['purposes']))} |")

    out += ["", "## License Texts", "",
            "The full text of MPL-2.0 is at <https://www.mozilla.org/MPL/2.0/>.", ""]
    for spdx_id in sorted(texts):
        out += [f"### {spdx_id}", "", "```", (texts[spdx_id] or spdx_text(spdx_id)).strip(), "```", ""]
    ipadic = (ROOT / "shared/data/src/commonMain/composeResources/files/ipadic-COPYING.txt").read_text(encoding="utf-8")
    out += ["### IPADIC", "", "```", ipadic.strip(), "```", ""]

    Path(output).write_text("\n".join(out), encoding="utf-8", newline="\n")
    print(f"{len(NATIVE)} 엔진·데이터, {len(libraries)} Gradle, {len(crates)} Rust → {output}")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: generate-oss-notices.py <출력 경로>")
    main(sys.argv[1])
