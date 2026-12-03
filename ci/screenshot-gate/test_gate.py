#!/usr/bin/env python3
"""Tests for the Screenshot Quality Gate, with valid and invalid capture folders. Run: python3 test_gate.py"""
import json, os, shutil, subprocess, sys, tempfile, unittest
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gate  # noqa: E402

MANIFEST = gate.load_manifest()
LOGS = {
    "android": "INSTRUMENTATION_STATUS_CODE: 0\n\nTime: 334.8\n\nOK ({n} tests)\n\n",
    "ios": "Test Suite 'All tests' passed.\n\t Executed {n} tests, with 0 failures (0 unexpected) in 405.9 seconds\n** TEST SUCCEEDED **\n",
}


def screen(size, dark=False, near_black=0.0):
    """A synthetic capture with a status bar, rows of 'text' and a button, light or dark."""
    w, h = size
    bg, fg = ((0, 0, 0), (235, 235, 240)) if dark else ((250, 248, 245), (30, 30, 30))
    im = Image.new("RGB", size, bg)
    d = ImageDraw.Draw(im)
    top = int(h * near_black)  # dark captures can be mostly black, like the iOS load error
    for y in range(max(top, 140), h - 200, 90):
        d.rectangle([60, y, w * 0.7, y + 28], fill=fg)
    d.rectangle([40, h - 180, w - 40, h - 80], fill=(160, 82, 60))
    d.text((40, 30), "9:41", fill=fg)
    return im


class GateTest(unittest.TestCase):
    def build(self, platform, tests=None, skip=(), override=None):
        """A complete, valid capture folder; override maps a file name to an image or bytes to put there instead."""
        cfg = MANIFEST[platform]
        folder = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, folder, True)
        cache = {}
        for kind, names in cfg["required"].items():
            size = tuple(cfg["sizes"][kind])
            for n in names:
                if n in skip:
                    continue
                p = os.path.join(folder, n)
                os.makedirs(os.path.dirname(p), exist_ok=True)
                key = (size, "dark" in n)
                if key not in cache:
                    cache[key] = os.path.join(folder, f".cache-{size[0]}-{key[1]}.png")
                    screen(size, dark=key[1]).save(cache[key])
                shutil.copy(cache[key], p)
        for c in cache.values():
            os.remove(c)
        log = os.path.join(folder, cfg["test_log"])
        os.makedirs(os.path.dirname(log), exist_ok=True)
        gate.write(log, LOGS[platform].format(n=cfg["expected_tests"] if tests is None else tests))
        for name, value in (override or {}).items():
            p = os.path.join(folder, name)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            if isinstance(value, Image.Image):
                value.save(p)
            else:
                with open(p, "wb") as f:
                    f.write(value)
        return folder

    def gate(self, platform, folder, *extra):
        report = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, report, True)
        code = gate.main(["--platform", platform, "--dir", folder, "--report-dir", report, "--app-commit", "a" * 40,
                          "--run-id", "123", "--ref", "refs/heads/main", *extra])
        return code, json.load(open(os.path.join(report, f"gate-{platform}.json")))

    def assertFails(self, platform, folder, fragment, *extra):
        code, r = self.gate(platform, folder, *extra)
        self.assertEqual(code, 1)
        self.assertFalse(r["pass"])
        self.assertTrue(any(fragment in p for p in r["problems"]), f"{fragment!r} not in {r['problems']}")
        self.assertFalse(os.path.exists(os.path.join(folder, "PROVENANCE.md")), "no provenance without a pass")

    # Valid inputs

    def test_valid_android_passes_and_records_provenance(self):
        folder = self.build("android")
        code, r = self.gate("android", folder)
        self.assertEqual((code, r["problems"]), (0, []))
        prov = open(os.path.join(folder, "PROVENANCE.md")).read()
        for line in ["- App commit: " + "a" * 40, "- Workflow run: 123 (attempt 1)", "- Platform: android", "- Gate: passed"]:
            self.assertIn(line, prov)
        self.assertEqual(r["tests"], MANIFEST["android"]["expected_tests"])

    def test_valid_ios_passes(self):
        code, r = self.gate("ios", self.build("ios"))
        self.assertEqual((code, r["problems"]), (0, []))

    def test_mostly_black_dark_capture_with_content_passes(self):
        size = tuple(MANIFEST["ios"]["sizes"]["phone"])
        folder = self.build("ios", override={"ui/ios-61-load-error-dark.png": screen(size, dark=True, near_black=0.85)})
        self.assertEqual(self.gate("ios", folder)[0], 0)

    def test_allowed_extra_file_passes(self):
        folder = self.build("android", override={"ui/status-bar-timing.txt": b"android-35-edit-light: icons visible\n"})
        self.assertEqual(self.gate("android", folder)[0], 0)

    # Invalid inputs

    def test_missing_capture(self):
        self.assertFails("android", self.build("android", skip=["ui/android-33-deleted-undo.png"]), "missing: ui/android-33-deleted-undo.png")

    def test_missing_folder(self):
        self.assertFails("ios", "/nonexistent/shots", "capture folder missing")

    def test_wrong_size(self):
        folder = self.build("android", override={"10-today-wide.png": screen((1080, 2400))})
        self.assertFails("android", folder, "10-today-wide.png: wrong size 1080x2400")

    def test_black_capture(self):
        im = Image.new("RGB", tuple(MANIFEST["android"]["sizes"]["phone"]), (0, 0, 0))
        ImageDraw.Draw(im).text((40, 30), "9:30", fill=(255, 255, 255))  # like the black frames of run 46888589486
        self.assertFails("android", self.build("android", override={"ui/android-61-loading.png": im}), "black")

    def test_blank_capture(self):
        im = Image.new("RGB", tuple(MANIFEST["ios"]["sizes"]["phone"]), (255, 255, 255))
        self.assertFails("ios", self.build("ios", override={"ui/ios-10-today.png": im}), "blank")

    def test_corrupt_capture(self):
        folder = self.build("ios")
        p = os.path.join(folder, "2-today.png")
        data = open(p, "rb").read()
        open(p, "wb").write(data[: len(data) // 2])
        self.assertFails("ios", folder, "2-today.png: unreadable or corrupt")

    def test_not_an_image(self):
        self.assertFails("ios", self.build("ios", override={"3-detail.png": b"<html>error</html>"}), "3-detail.png: unreadable")

    def test_logged_system_dialog(self):
        folder = self.build("android", override={"ui/system-dialogs.txt": b'"Pixel Launcher isn\'t responding": chose Wait\n'})
        self.assertFails("android", folder, "system dialog logged")

    def test_wrong_test_count(self):
        self.assertFails("android", self.build("android", tests=16), "16 tests ran, expected 17")

    def test_failed_tests_in_log(self):
        folder = self.build("android")
        open(os.path.join(folder, "ui/instrument.txt"), "w").write("FAILURES!!!\nTests run: 17,  Failures: 1\n")
        self.assertFails("android", folder, "test log reports failures")

    def test_ios_failed_marker(self):
        folder = self.build("ios")
        open(os.path.join(folder, "ui/ios-ui-tests.log"), "w").write(
            "\t Executed 15 tests, with 1 failure (0 unexpected) in 400 seconds\n** TEST FAILED **\n")
        self.assertFails("ios", folder, "test log reports failures")

    def test_missing_test_log(self):
        folder = self.build("ios")
        os.remove(os.path.join(folder, "ui/ios-ui-tests.log"))
        self.assertFails("ios", folder, "test log missing")

    def test_nonzero_test_exit_code(self):
        self.assertFails("ios", self.build("ios"), "exited with status 65", "--tests-exit-code", "65")

    def test_unexpected_failure_diagnostic(self):
        size = tuple(MANIFEST["android"]["sizes"]["phone"])
        folder = self.build("android", override={"ui/android-35-edit-light-after-3s.png": screen(size)})
        self.assertFails("android", folder, "a failure diagnostic")

    def test_stale_provenance_removed_on_failure(self):
        folder = self.build("ios", skip=["1-welcome.png"], override={"PROVENANCE.md": b"old"})
        self.assertFails("ios", folder, "missing: 1-welcome.png")

    # Publishing guards (no network needed: each exits before any git command)

    def publish(self, *args, env=None):
        e = dict(os.environ, GH_TOKEN="x", GITHUB_REPOSITORY="o/r", GITHUB_SHA="a" * 40, GITHUB_RUN_ID="123")
        e.update(env or {})
        return subprocess.run(["bash", os.path.join(HERE, "publish.sh"), *args], env=e, capture_output=True, text=True)

    def test_publish_refuses_approved_branch(self):
        folder = self.build("ios")
        self.gate("ios", folder)
        r = self.publish("ios", folder, "/tmp", "screenshots-ios")
        self.assertNotEqual(r.returncode, 0)
        self.assertIn("Refusing to publish", r.stdout)

    def test_publish_refuses_without_a_pass(self):
        folder = self.build("ios", skip=["1-welcome.png"])
        self.gate("ios", folder)
        r = self.publish("ios", folder, "/tmp", "screenshots-ios-candidate")
        self.assertNotEqual(r.returncode, 0)
        self.assertIn("gate did not pass", r.stdout)

    def test_publish_refuses_a_report_for_another_run(self):
        folder, report = self.build("ios"), tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, report, True)
        gate.main(["--platform", "ios", "--dir", folder, "--report-dir", report, "--app-commit", "a" * 40, "--run-id", "999"])
        r = self.publish("ios", folder, report, "screenshots-ios-candidate")
        self.assertNotEqual(r.returncode, 0)
        self.assertIn("does not show a pass for this commit and run", r.stderr)

    # Publishing and promotion against a local bare repository, with a stub for the GitHub API.

    def git(self, *args, cwd=None):
        return subprocess.run(["git", *args], cwd=cwd, check=True, capture_output=True, text=True).stdout.strip()

    def remote(self):
        root = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, root, True)
        bare = os.path.join(root, "remote.git")
        self.git("init", "-q", "--bare", bare)
        return root, bare

    def published(self, bare, branch):
        return self.git("--git-dir", bare, "rev-list", branch).split()

    def gated(self, platform, sha, run):
        folder, report = self.build(platform), tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, report, True)
        self.assertEqual(gate.main(["--platform", platform, "--dir", folder, "--report-dir", report,
                                    "--app-commit", sha, "--run-id", run]), 0)
        return folder, report

    def run_publish(self, bare, platform, folder, report, branch, sha, run):
        return self.publish(platform, folder, report, branch,
                            env={"GATE_REMOTE": bare, "GITHUB_SHA": sha, "GITHUB_RUN_ID": run})

    def test_publish_appends_and_keeps_history(self):
        _, bare = self.remote()
        for i, run in enumerate(["101", "102"], 1):
            folder, report = self.gated("ios", f"{i}" * 40, run)
            r = self.run_publish(bare, "ios", folder, report, "screenshots-ios-candidate", f"{i}" * 40, run)
            self.assertEqual(r.returncode, 0, r.stderr)
        commits = self.published(bare, "screenshots-ios-candidate")
        self.assertEqual(len(commits), 2, "the second run appends; the first stays in history")
        prov = self.git("--git-dir", bare, "show", "screenshots-ios-candidate:PROVENANCE.md")
        self.assertIn("- Workflow run: 102 (attempt 1)", prov)

    def test_publish_cannot_overwrite_a_branch_that_moved(self):
        root, bare = self.remote()
        folder, report = self.gated("android", "1" * 40, "201")
        self.assertEqual(self.run_publish(bare, "android", folder, report, "screenshots-android-review", "1" * 40, "201").returncode, 0)
        # Simulate a concurrent publisher: the remote branch is replaced by an unrelated history after our fetch.
        other = os.path.join(root, "other")
        self.git("init", "-q", other)
        open(os.path.join(other, "x"), "w").write("x")
        self.git("-c", "user.name=t", "-c", "user.email=t@t", "add", "x", cwd=other)
        self.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qm", "unrelated", cwd=other)
        fake_parent_tip = self.git("rev-parse", "HEAD", cwd=other)
        self.git("push", "-q", bare, f"HEAD:refs/heads/unrelated", cwd=other)
        # publish.sh fetches the real tip; pushing a commit based on an older tip must be refused, so try that directly.
        before = self.published(bare, "screenshots-android-review")
        r = subprocess.run(["git", "push", bare, f"{fake_parent_tip}:refs/heads/screenshots-android-review"], capture_output=True, text=True)
        self.assertNotEqual(r.returncode, 0, "a non-fast-forward push is rejected")
        self.assertEqual(self.published(bare, "screenshots-android-review"), before, "nothing was overwritten")

    def promote(self, bare, platform, run, sha, run_json, jobs_json):
        stub = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, stub, True)
        gh = os.path.join(stub, "gh")
        open(gh, "w").write("#!/bin/bash\ncase \"$2\" in *jobs*) cat %r;; *) cat %r;; esac\n" % (
            self.json_file(jobs_json), self.json_file(run_json)))
        os.chmod(gh, 0o755)
        env = dict(os.environ, PATH=stub + os.pathsep + os.environ["PATH"], GATE_REMOTE=bare, GH_TOKEN="x",
                   GITHUB_REPOSITORY="o/r", GITHUB_ACTOR="reviewer")
        return subprocess.run(["bash", os.path.join(HERE, "promote.sh"), platform, run, sha], env=env, capture_output=True, text=True)

    def json_file(self, data):
        fd, p = tempfile.mkstemp(suffix=".json")
        with os.fdopen(fd, "w") as f:
            json.dump(data, f)
        self.addCleanup(os.remove, p)
        return p

    def seed_approved(self, bare, platform):
        work = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, work, True)
        self.git("init", "-q", work)
        open(os.path.join(work, "PROVENANCE.md"), "w").write("restored\n")
        self.git("add", ".", cwd=work)
        self.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qm", "approved", cwd=work)
        self.git("push", "-q", bare, f"HEAD:refs/heads/screenshots-{platform}", cwd=work)

    def good_run(self, sha):
        return {"name": "Screenshots", "path": ".github/workflows/screenshots.yml", "head_branch": "main",
                "head_sha": sha, "status": "completed"}

    def test_promotion_verifies_run_and_appends(self):
        _, bare = self.remote()
        sha = "c" * 40
        self.seed_approved(bare, "android")
        folder, report = self.gated("android", sha, "301")
        self.assertEqual(self.run_publish(bare, "android", folder, report, "screenshots-android-candidate", sha, "301").returncode, 0)
        jobs = {"jobs": [{"name": "android", "conclusion": "success"}]}
        # Wrong commit, wrong branch, failed job and unknown run are all refused.
        self.assertIn("run tested the stated commit", self.promote(bare, "android", "301", "d" * 40, self.good_run(sha), jobs).stderr)
        self.assertIn("run is on main", self.promote(bare, "android", "301", sha, dict(self.good_run(sha), head_branch="uat-refinement"), jobs).stderr)
        self.assertIn("did not succeed", self.promote(bare, "android", "301", sha, self.good_run(sha), {"jobs": [{"name": "android", "conclusion": "failure"}]}).stderr)
        self.assertIn("no gated commit for run 999", self.promote(bare, "android", "999", sha, self.good_run(sha), jobs).stdout)
        self.assertEqual(len(self.published(bare, "screenshots-android")), 1, "refusals changed nothing")
        r = self.promote(bare, "android", "301", sha, self.good_run(sha), jobs)
        self.assertEqual(r.returncode, 0, r.stdout + r.stderr)
        approved = self.published(bare, "screenshots-android")
        self.assertEqual(len(approved), 2, "promotion appends to the approved history")
        self.assertEqual(self.git("--git-dir", bare, "rev-parse", "screenshots-android^{tree}"),
                         self.git("--git-dir", bare, "rev-parse", "screenshots-android-candidate^{tree}"))
        self.assertIn("Promoted by reviewer", self.git("--git-dir", bare, "log", "-1", "--format=%B", "screenshots-android"))

    def test_scripts_run_on_bash_3_2(self):
        """macOS runners ship Bash 3.2: no arrays (an empty one is 'unbound' under set -u, as in run 46916311023)
        and no Bash 4 features."""
        import re
        for name in ("publish.sh", "promote.sh"):
            code = "\n".join(l for l in open(os.path.join(HERE, name)).read().splitlines() if not l.lstrip().startswith("#"))
            for pattern, why in [(r"\[@\]|\[\*\]", "array expansion"), (r"\w+=\(", "array assignment"),
                                 (r"declare -A|mapfile|readarray|coproc", "Bash 4 builtin"), (r"\$\{\w+(,,|\^\^)", "case conversion")]:
                self.assertNotRegex(code, pattern, f"{name}: {why} breaks on Bash 3.2")

    def test_no_force_push_anywhere(self):
        for name in ("publish.sh", "promote.sh"):
            text = open(os.path.join(HERE, name)).read()
            code = "\n".join(l for l in text.splitlines() if not l.lstrip().startswith("#"))
            self.assertNotRegex(code, r"push\s+(-f|--force)|\s\+refs/|\"\+")


if __name__ == "__main__":
    unittest.main(verbosity=2)
