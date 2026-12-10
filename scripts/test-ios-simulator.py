#!/usr/bin/env python3
"""Run native host/UI acceptance on an explicitly selected disposable QA Simulator."""
import argparse
import datetime
import os
import json
import shutil
from pathlib import Path
import stat
import subprocess
import tempfile

REPOSITORY = Path(__file__).resolve().parents[1]
BUNDLE_ID = "dev.kbzhu.diary"


def sim(*arguments, required=True):
    result = subprocess.run(["xcrun", "simctl", *arguments], capture_output=True, text=True)
    if required and result.returncode:
        raise RuntimeError(result.stderr.strip())
    return result.stdout.strip() if result.returncode == 0 else None


def container(device):
    value = sim("get_app_container", device, BUNDLE_ID, "data", required=False)
    return Path(value) if value else None


def execute(command, environment):
    process = subprocess.Popen(command, cwd=REPOSITORY, env=environment)
    try:
        returncode = process.wait()
    except BaseException:
        process.terminate()
        try: process.wait(timeout=30)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()
        raise
    if returncode:
        raise subprocess.CalledProcessError(returncode, command)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--qa-simulator", required=True, help="UUID of a disposable QA Simulator, never a personal installation")
    parser.add_argument("--derived-data", type=Path, default=Path(tempfile.gettempdir()) / "kbzhu-ios-acceptance")
    parser.add_argument("--result-bundle", type=Path, help="New .xcresult path; must not already exist")
    parser.add_argument("--only-testing", action="append", default=[], help="Optional Xcode target/class/method filter; may be repeated")
    arguments = parser.parse_args()
    device = arguments.qa_simulator
    derived = arguments.derived_data.expanduser().resolve()
    stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d-%H%M%S")
    result = (arguments.result_bundle or derived / ("acceptance-" + stamp + ".xcresult")).expanduser().resolve()
    if result.exists():
        parser.error("The result bundle already exists; choose a new path")

    # An explicit UUID and the test runner's device/container checks prevent fixture
    # writes from following a guessed device or a parallel Simulator clone.
    sim("bootstatus", device, "-b")
    sim("terminate", device, BUNDLE_ID, required=False)
    original_container = container(device)
    original_file = original_container / "Library/Application Support/diary.json" if original_container else None
    original_bytes = original_file.read_bytes() if original_file and original_file.exists() else None
    original_directory = original_file.parent if original_file else None
    original_mode = stat.S_IMODE(original_directory.stat().st_mode) if original_directory and original_directory.exists() else 0o700
    environment = os.environ.copy()
    common = ["xcodebuild", "-project", "iosApp/iosApp.xcodeproj", "-scheme", "iosApp", "-configuration", "Debug",
              "-destination", "platform=iOS Simulator,id=" + device, "-derivedDataPath", str(derived),
              "-parallel-testing-enabled", "NO", "CODE_SIGNING_ALLOWED=NO"]
    # A private recovery snapshot survives an abrupt runner termination. It is
    # removed only after successful restoration; diary contents are never printed.
    backup = Path(tempfile.mkdtemp(prefix="kbzhu-ios-qa-backup-"))
    if original_bytes is not None:
        (backup / "diary.json").write_bytes(original_bytes)
        (backup / "diary.json").chmod(0o600)
    (backup / "recovery.json").write_text(json.dumps({
        "simulator": device, "bundle": BUNDLE_ID, "file_existed": original_bytes is not None,
        "directory_mode": original_mode,
    }))
    print("Private QA recovery snapshot:", backup, flush=True)
    fixtures_started = False
    try:
        execute(common + ["build-for-testing"], environment)
        sim("install", device, str(derived / "Build/Products/Debug-iphonesimulator/iosApp.app"))
        live = container(device)
        if live is None:
            raise RuntimeError("The QA app was not installed")
        directory = live / "Library/Application Support"
        directory.mkdir(parents=True, exist_ok=True)
        fixtures_started = True
        directory.chmod(original_mode | stat.S_IWUSR)
        (directory / "diary.json").write_bytes(b"{}")
        environment["TEST_RUNNER_KBZHU_QA_APP_DATA_PATH"] = str(live)
        filters = ["-only-testing:" + value for value in arguments.only_testing]
        execute(common + ["-resultBundlePath", str(result), *filters, "test-without-building"], environment)
        summary = json.loads(subprocess.check_output([
            "xcrun", "xcresulttool", "get", "test-results", "summary", "--path", str(result),
        ], text=True))
        if summary["failedTests"] or summary["skippedTests"] or not summary["passedTests"]:
            raise RuntimeError("QA acceptance requires executed tests with no failures or skips")
        print("Passed Xcode checks:", summary["passedTests"], "; skipped:", summary["skippedTests"])
        print("Xcode acceptance results:", result)
    finally:
        sim("terminate", device, BUNDLE_ID, required=False)
        if fixtures_started:
            live = container(device)
            if live is None:
                raise RuntimeError("Cannot restore QA data: application container is unavailable")
            directory = live / "Library/Application Support"
            directory.mkdir(parents=True, exist_ok=True)
            directory.chmod(original_mode | stat.S_IWUSR)
            file = directory / "diary.json"
            if original_bytes is None:
                file.unlink(missing_ok=True)
            else:
                file.write_bytes(original_bytes)
                if file.read_bytes() != original_bytes:
                    raise RuntimeError("QA data restoration did not preserve the original bytes")
            directory.chmod(original_mode)
            print("Original QA diary bytes and directory permissions restored.")
        shutil.rmtree(backup)


if __name__ == "__main__":
    main()
