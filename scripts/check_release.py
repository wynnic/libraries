"""Looks into the finished packages before they go out: check_release.py python-v0.1.0 python/dist"""

import re
import sys
import tarfile
import zipfile
from collections.abc import Iterator
from pathlib import Path

ROOT = Path(__file__).parents[1]
JAVA_EXTRAS = r"META-INF/(MANIFEST\.MF|LICENSE)|fabric\.mod\.json"
# The end of each package's name, and the files that it may hold.
PACKAGES = {
    "typescript": {".tgz": r"package/(package\.json|README\.md|LICENSE|dist/[a-z-]+\.(js|d\.ts))"},
    "python": {
        ".whl": r"[a-z0-9]+/(\w+\.py|py\.typed)|[a-z0-9.-]+-info/(METADATA|WHEEL|RECORD|licenses/LICENSE)",
        ".tar.gz": r"[a-z0-9.-]+/(PKG-INFO|pyproject\.toml(\.orig)?|README\.md|LICENSE|src/[a-z0-9]+/(\w+\.py|py\.typed))",
    },
    "java": {
        "-sources.jar": rf"{JAVA_EXTRAS}|[a-z0-9/]+/[A-Z]\w*\.java",
        "-javadoc.jar": r".+",
        ".jar": rf"{JAVA_EXTRAS}|[a-z0-9/]+/[A-Z][\w$]*\.class",
        ".pom": "",
        ".module": "",
    },
}
UNWANTED_FILES = re.compile(r"test|stand.?in|minecraft|writetypes|\.env", re.IGNORECASE)
# The [h] keeps rename.py from changing this one.
UNWANTED_TEXT = re.compile(
    rb"place[h]older|not released yet|Do Not Upload|\"private\": true|scyu\.dev|127\.0\.0\.1|localhost|/Users/|/home/|-----BEGIN|platform_secret_\w", re.IGNORECASE)


def files_in(package: Path) -> Iterator[tuple[str, bytes]]:
    if package.name.endswith("gz"):
        with tarfile.open(package) as archive:
            for member in archive:
                if not member.isdir():
                    content = archive.extractfile(member)
                    yield member.name, content.read() if content else b""
    elif package.suffix in (".whl", ".jar"):
        with zipfile.ZipFile(package) as archive:
            for name in archive.namelist():
                if not name.endswith("/"):
                    yield name, archive.read(name)


def problems(tag: str, folder: Path) -> Iterator[str]:
    language, _, version = tag.partition("-v")
    if language not in PACKAGES or not re.fullmatch(r"\d+\.\d+\.\d+", version):
        yield f"{tag} is no tag for a release, such as python-v0.1.0"
        return
    if f"\n## {version} " not in (ROOT / language / "CHANGELOG.md").read_text("utf-8"):
        yield f"{language}/CHANGELOG.md says nothing about {version}"
    packages = [path for path in folder.rglob("*") if path.is_file() and re.search(r"\.(tgz|whl|gz|jar|pom|module)$", path.name)]
    for ending, allowed in PACKAGES[language].items():
        fitting = [path for path in packages if path.name.endswith(ending)
                   and not (ending == ".jar" and path.name.endswith(("-sources.jar", "-javadoc.jar")))]
        if len(fitting) != 1 or f"-{version}" not in fitting[0].name:
            yield f"There must be one package of {version} that ends in {ending}, not {[path.name for path in fitting]}"
            continue
        package = fitting[0]
        inside = dict(files_in(package))
        if allowed and not any(re.search(r"(^|/)LICENSE$", name) for name in inside):
            yield f"{package.name} has no licence"
        for name, content in (inside or {package.name: package.read_bytes()}).items():
            if inside and (not re.fullmatch(allowed, name) or UNWANTED_FILES.search(name)):
                yield f"{package.name} holds {name}"
            if ending == "-javadoc.jar":
                if not name.endswith(".html"):
                    continue
                content = re.sub(rb"place[h]older=", b"", content)
            if found := UNWANTED_TEXT.search(content):
                yield f"{package.name} has {found[0].decode()!r} in {name}"


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    if found := list(problems(sys.argv[1], Path(sys.argv[2]))):
        sys.exit("\n".join(found))
    print("The packages are fine.")
