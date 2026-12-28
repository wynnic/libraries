import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest import mock

import check_release

FILES = {"-sources.jar": "a/B.java", "-javadoc.jar": "a/B.html", ".jar": "a/B.class"}


class CheckRelease(unittest.TestCase):
    def problems(self, tag: str = "java-v0.1.0", **more: str) -> list[str]:
        with tempfile.TemporaryDirectory() as folder:
            root, packages = Path(folder), Path(folder, "packages")
            (root / "java").mkdir()
            packages.mkdir()
            (root / "java/CHANGELOG.md").write_text("# Changes\n\n## 0.1.0 - 2027-01-01\n")
            for ending, file in FILES.items():
                with zipfile.ZipFile(packages / f"lib-0.1.0{ending}", "w") as jar:
                    for name, text in {"META-INF/LICENSE": "MIT", file: "", **(more if ending == ".jar" else {})}.items():
                        jar.writestr(name, text)
            (packages / "lib-0.1.0.pom").write_text("<project/>")
            (packages / "lib-0.1.0.module").write_text("{}")
            with mock.patch.object(check_release, "ROOT", root):
                return list(check_release.problems(tag, packages))

    def test_good_packages_pass(self) -> None:
        self.assertEqual(self.problems(), [])

    def test_each_mistake_is_found(self) -> None:
        for mistake in ({"a/BTest.class": ""}, {".env": ""}, {"notes.txt": ""}, {"a/C.class": "https://api-test.scyu.dev"}, {"a/C.class": "NOT RELEASED YET"}):
            with self.subTest(mistake):
                self.assertTrue(self.problems(**mistake))

    def test_the_tag_must_fit(self) -> None:
        for tag in ("java-v0.2.0", "java-v0.1", "rust-v0.1.0"):
            with self.subTest(tag):
                self.assertTrue(self.problems(tag))


if __name__ == "__main__":
    unittest.main()
