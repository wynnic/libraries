import inspect
import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from placeholder import Client

TESTS = Path(__file__).parent
SOURCE = TESTS.parent / "src"
WITHOUT_DISCORD = TESTS / "without_discord"
README = (TESTS.parent / "README.md").read_text("utf-8")
EXAMPLES = re.findall(r"```python\n(.+?)```(?:\n\n```text\n(.+?)```)?", README, re.DOTALL)


class ReadmeTest(unittest.TestCase):
    def test_it_has_examples_and_fewer_than_100_lines(self) -> None:
        self.assertTrue(EXAMPLES)
        self.assertTrue(any("AsyncClient(" in code for code, _ in EXAMPLES))
        self.assertLess(len(README.splitlines()), 100)

    def test_the_examples_have_the_right_types_and_output(self) -> None:
        for number, (code, output) in enumerate(EXAMPLES, 1):
            with self.subTest(f"Example {number}"), tempfile.TemporaryDirectory() as folder:
                Path(folder, "example.py").write_text(code, "utf-8")
                self.run_in(folder, "-m", "mypy", "--strict", "example.py")
                # With -S, Python finds nothing but its standard library and our source.
                program = ("-S", str(TESTS / "answer_from_cases.py"), "example.py")
                self.run_in(folder, *program)
                # Run again, because one example goes on where it stopped.
                printed = self.run_in(folder, *program)
                if "import discord" in code:
                    self.assertEqual(printed, "Aequitas, Another Guild\n")
                elif output:
                    self.assertEqual(printed, output)

    def run_in(self, folder: str, *options: str) -> str:
        paths = {"PYTHONPATH": os.pathsep.join(map(str, (SOURCE, WITHOUT_DISCORD))), "MYPYPATH": str(WITHOUT_DISCORD)}
        done = subprocess.run([sys.executable, *options], cwd=folder, env=os.environ | paths, capture_output=True, encoding="utf-8")
        self.assertEqual(done.returncode, 0, done.stdout + done.stderr)
        return done.stdout

    def test_it_lists_every_method(self) -> None:
        for subject, methods in vars(Client()).items():
            for method, _ in inspect.getmembers(methods, inspect.ismethod):
                if not method.startswith("_"):
                    self.assertIn(f"`{subject}.{method}(", README)


if __name__ == "__main__":
    unittest.main()
