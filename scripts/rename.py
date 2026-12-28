"""Gives the libraries their name, once: python3 scripts/rename.py townlamp dev.townlamp townlamp/libraries

The three are the name, the domain of the platform backwards, and the repository on GitHub.
"""

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).parents[1]
OLD = "placeholder"


def git(*command: str) -> list[str]:
    return subprocess.run(["git", *command], cwd=ROOT, check=True, capture_output=True, text=True).stdout.splitlines()


def main() -> None:
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    name, group, repository = sys.argv[1:]
    for value, pattern in ((name, r"[a-z][a-z0-9]+"), (group, r"[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+"), (repository, r"[\w-]+/[\w.-]+")):
        if not re.fullmatch(pattern, value) or OLD in value:
            sys.exit(f"{value} doesn't fit. {__doc__}")
    if git("status", "--porcelain"):
        sys.exit("Commit your changes first, so that you can take this back.")

    everywhere = [
        (r", and the name is a placeholder", ""),
        (r'  "private": true,\n', ""),
        (r'classifiers = \["Private :: Do Not Upload"\]\n', ""),
        (r"github\.com/placeholder/placeholder", f"github.com/{repository}"),
    ]
    in_java = [
        (r"placeholder:placeholder", f"{group}:{name}"),
        (r'group = "placeholder"', f'group = "{group}"'),
        (r"placeholder(?=[.;])", group),
        (r"placeholder(?=/)", group.replace(".", "/")),
    ]
    for file in git("ls-files"):
        path = ROOT / file
        if path == Path(__file__).resolve():
            continue
        try:
            before = path.read_bytes().decode("utf-8")
        except UnicodeDecodeError:
            continue
        in_java_folder = file.startswith("java/")
        after = before
        for pattern, new in everywhere:
            after = re.sub(pattern, new, after)
        if file == "README.md":
            after = re.sub(r"(?<=import )placeholder(?=\.\*;)", group, after)
        elif in_java_folder:
            for pattern, new in in_java:
                after = re.sub(pattern, new, after)
        after = after.replace(OLD, name)
        if after != before:
            path.write_bytes(after.encode("utf-8"))
        moved = ROOT / file.replace(f"/{OLD}/", f"/{group.replace('.', '/') if in_java_folder else name}/")
        if moved != path:
            moved.parent.mkdir(parents=True, exist_ok=True)
            path.rename(moved)

    Path(__file__).unlink()
    files = [file for file in git("ls-files", "--cached", "--others", "--exclude-standard") if (ROOT / file).is_file()]
    left = [file for file in files if OLD in file.lower() or OLD.encode() in (ROOT / file).read_bytes().lower()]
    if left:
        sys.exit(f"The old name is still in {', '.join(left)}. Take everything back with \"git add -A && git reset --hard\", and mend rename.py.")
    print("Done. Now run all checks.")


main()
