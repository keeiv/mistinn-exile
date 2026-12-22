"""What the automatic release (.github/workflows/auto-release.yml) has to do now.

Prints, and writes to GITHUB_OUTPUT when it is set:
  action   none: fewer than EVERY commits since the last release
           open: time for a new version; `version` is the one to propose
           tag:  main carries a version that has no tag yet; `commit` is the commit that set it
  version  the version that goes with the action
  commit   the commit to tag (tag only)
  count    commits on main since the last release

Run it with --now to propose a version whatever the count, as long as there is anything to release.

Versions are numbered 1.2.x from the nether reactor on: the automatic release only ever counts the last number up, and
the first two move only by hand, for an update large enough to be named. Nothing below FLOOR is a version any more.
"""
import os
import re
import subprocess
import sys

EVERY = 20
VERSION = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")
FLOOR = "1.2.0"


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True, encoding="utf-8").stdout.strip()


def number(version):
    return tuple(int(part) for part in version.split("."))


def current():
    found = re.search(r"^version=(.*)$", git("show", "HEAD:gradle.properties"), re.M)
    version = found.group(1).strip() if found else ""
    if not VERSION.match(version):
        sys.exit(f"::error file=gradle.properties::version is '{version}', which is not X.Y.Z. "
                 "There is no next version after a version that is not one. Write it as three numbers.")
    if number(version) < number(FLOOR):
        sys.exit(f"::error file=gradle.properties::version is {version}, but versions start at {FLOOR} now. "
                 f"Set it to {FLOOR} or above through a pull request.")
    return version


def plan(now):
    version = current()
    released = [tag[1:] for tag in git("tag", "--merged", "HEAD", "--list", "v*").split() if VERSION.match(tag[1:])]
    if not released:
        sys.exit("::error::No vX.Y.Z tag is reachable from here, so there is nothing to count from. "
                 "Check out with fetch-depth: 0, or release the first version by hand.")
    last = max(released, key=number)
    count = int(git("rev-list", "--count", f"v{last}..HEAD"))
    if number(version) > number(last):
        commit = git("log", "-1", "--format=%H", "-G^version=", "--", "gradle.properties")
        return {"action": "tag", "version": version, "commit": commit, "count": count}
    if number(version) < number(last):
        sys.exit(f"::error file=gradle.properties::version is {version}, but v{last} is already out. "
                 f"Versions go up. Set it to {last} through a pull request.")
    major, minor, patch = number(last)
    due = count >= EVERY or now and count > 0
    return {"action": "open" if due else "none", "version": f"{major}.{minor}.{patch + 1}", "commit": "", "count": count}


def main():
    lines = [f"{key}={value}" for key, value in plan("--now" in sys.argv[1:]).items()]
    print("\n".join(lines))
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            out.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
