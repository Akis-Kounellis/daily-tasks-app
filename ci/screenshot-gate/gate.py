#!/usr/bin/env python3
"""Screenshot Quality Gate.

Checks a staged capture folder before anything is published: the UI tests passed with the expected number of tests,
every required capture is present, readable and the right size, none is black or blank, no system dialog was logged,
and nothing unexpected (such as a failure diagnostic) is in the folder. It always writes a report; it writes
PROVENANCE.md only when every check passes. Exit status: 0 pass, 1 fail, 2 usage error.

Usage:
  gate.py --platform android --dir shots/android --report-dir shots/gate-android \
          --app-commit SHA --run-id ID [--run-attempt N] [--ref REF] [--run-url URL] [--tests-exit-code N]

Pillow is the only dependency. See README.md for what the gate cannot detect.
"""
import argparse, datetime, hashlib, json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))


def read(path, mode="r"):
    with open(path, mode, **({} if "b" in mode else {"errors": "replace"})) as f:
        return f.read()


def write(path, text):
    with open(path, "w") as f:
        f.write(text)


def load_manifest(path=None):
    with open(path or os.path.join(HERE, "manifest.json")) as f:
        return json.load(f)


def image_problem(path, size, th):
    """Returns None when the image is usable, or a short reason when it isn't."""
    from PIL import Image, ImageStat, UnidentifiedImageError
    try:
        with Image.open(path) as im:
            im.verify()  # structure and checksums
        with Image.open(path) as im:
            im.load()     # full decode: catches truncated data that verify() can miss
            actual = im.size
            grey = im.convert("L")
    except (UnidentifiedImageError, OSError, SyntaxError, ValueError) as e:
        return f"unreadable or corrupt ({e.__class__.__name__})"
    if list(actual) != list(size):
        return f"wrong size {actual[0]}x{actual[1]}, expected {size[0]}x{size[1]}"
    grey.thumbnail((240, 240))
    hist = grey.histogram()
    total = sum(hist)
    near_black = sum(hist[: th["near_black_level"] + 1]) / total
    sd = ImageStat.Stat(grey).stddev[0]
    if near_black >= th["black_fraction"]:
        return f"black ({near_black:.1%} of pixels near black)"
    if sd < th["blank_stddev"]:
        return f"blank (uniform, standard deviation {sd:.1f})"
    return None


def check_tests(cfg, folder, tests_exit_code):
    problems, count = [], None
    log_path = os.path.join(folder, cfg["test_log"])
    if tests_exit_code not in (None, 0):
        problems.append(f"UI test step exited with status {tests_exit_code}")
    if not os.path.isfile(log_path):
        return problems + [f"test log missing: {cfg['test_log']}"], None
    text = read(log_path)
    if re.search(cfg["test_fail_pattern"], text, re.M):
        problems.append("test log reports failures")
    counts = [int(m) for m in re.findall(cfg["test_pass_pattern"], text, re.M)]
    if not counts:
        problems.append("test log has no passing summary")
    else:
        count = counts[-1]
        if count != cfg["expected_tests"]:
            problems.append(f"{count} tests ran, expected {cfg['expected_tests']}")
    marker = cfg.get("test_success_marker")
    if marker and marker not in text:
        problems.append(f"test log lacks '{marker}'")
    return problems, count


def run(platform, folder, manifest, tests_exit_code=None):
    cfg, th = manifest[platform], manifest["thresholds"]
    problems, files = [], {}
    if not os.path.isdir(folder):
        return {"pass": False, "problems": [f"capture folder missing: {folder}"], "files": {}, "tests": None}
    test_problems, test_count = check_tests(cfg, folder, tests_exit_code)
    problems += test_problems
    required = {}
    for kind, names in cfg["required"].items():
        for n in names:
            required[n] = cfg["sizes"][kind]
    for name, size in sorted(required.items()):
        p = os.path.join(folder, name)
        if not os.path.isfile(p):
            problems.append(f"missing: {name}")
            continue
        why = image_problem(p, size, th)
        if why:
            problems.append(f"{name}: {why}")
        files[name] = hashlib.sha256(read(p, "rb")).hexdigest()
    for name in cfg["rejected_if_present"]:
        p = os.path.join(folder, name)
        if os.path.isfile(p) and os.path.getsize(p) > 0:
            first = read(p).strip().splitlines()[:3]
            problems.append(f"system dialog logged in {name}: " + " | ".join(first))
    allowed = set(required) | set(cfg["allowed_other_files"]) | set(cfg["rejected_if_present"]) | {"PROVENANCE.md"}
    for root, _, names in os.walk(folder):
        for n in names:
            rel = os.path.relpath(os.path.join(root, n), folder).replace(os.sep, "/")
            if rel.startswith(".git/"):
                continue
            if rel not in allowed:
                problems.append(f"unexpected file: {rel}" + (" (a failure diagnostic)" if "-after-3s" in rel else ""))
    return {"pass": not problems, "problems": problems, "files": files, "tests": test_count,
            "expected_tests": cfg["expected_tests"], "required": len(required)}


def provenance(platform, result, a):
    now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    lines = [
        f"# {platform.capitalize()} screenshots: provenance", "",
        "Published by the Screenshot Quality Gate. Candidate captures: not approved until a person reviews them and",
        "runs the Promote screenshots workflow.", "",
        f"- App commit: {a.app_commit}", f"- Ref: {a.ref or 'unknown'}", f"- Platform: {platform}",
        f"- Workflow run: {a.run_id} (attempt {a.run_attempt})" + (f", {a.run_url}" if a.run_url else ""),
        f"- UI tests: {result['tests']} passed of {result['expected_tests']} expected",
        f"- Gate: passed {result['required']} required captures (size, readable, not black, not blank), no system dialogs, no unexpected files",
        f"- Checked: {now}", "", "## Files (SHA-256)", "",
    ] + [f"- `{n}` {h}" for n, h in sorted(result["files"].items())]
    return "\n".join(lines) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--platform", required=True, choices=["android", "ios"])
    ap.add_argument("--dir", required=True)
    ap.add_argument("--report-dir", required=True)
    ap.add_argument("--app-commit", required=True)
    ap.add_argument("--run-id", required=True)
    ap.add_argument("--run-attempt", default="1")
    ap.add_argument("--ref", default="")
    ap.add_argument("--run-url", default="")
    ap.add_argument("--tests-exit-code", type=int, default=None)
    ap.add_argument("--manifest", default=None)
    a = ap.parse_args(argv)
    result = run(a.platform, a.dir, load_manifest(a.manifest), a.tests_exit_code)
    os.makedirs(a.report_dir, exist_ok=True)
    result.update(platform=a.platform, app_commit=a.app_commit, run_id=a.run_id, run_attempt=a.run_attempt, ref=a.ref)
    with open(os.path.join(a.report_dir, f"gate-{a.platform}.json"), "w") as f:
        json.dump(result, f, indent=1)
    verdict = "PASSED" if result["pass"] else "FAILED"
    summary = [f"## Screenshot Quality Gate: {a.platform} {verdict}", "",
               f"UI tests: {result['tests']} of {result.get('expected_tests')} expected. Required captures: {result.get('required')}.", ""]
    summary += [f"- {p}" for p in result["problems"]] or ["No problems found."]
    text = "\n".join(summary) + "\n"
    write(os.path.join(a.report_dir, f"gate-{a.platform}.md"), text)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as f:
            f.write(text)
    print(text)
    if result["pass"]:
        write(os.path.join(a.dir, "PROVENANCE.md"), provenance(a.platform, result, a))
        return 0
    stale = os.path.join(a.dir, "PROVENANCE.md")
    if os.path.exists(stale):
        os.remove(stale)
    return 1


if __name__ == "__main__":
    sys.exit(main())
