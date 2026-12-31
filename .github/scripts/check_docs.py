"""Checks the documentation: links, anchors, tables, unused images and that both READMEs match.

Run it from any folder: python .github/scripts/check_docs.py
It needs no packages. It does not check external links nor whether the diagrams render.
"""

import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SPANISH, ENGLISH = ROOT / "README.md", ROOT / "README.en.md"
DOCUMENTS = [SPANISH, ENGLISH, *sorted((ROOT / "mockups").rglob("*.md")), *sorted((ROOT / "docs").rglob("*.md"))]
# Text of the commands that is translated on purpose.
PLACEHOLDERS = {"TU_CONTRASEÑA": "YOUR_PASSWORD"}


def read(document):
    return document.read_text(encoding="utf-8")


def blank_code_blocks(text):
    """Empties the code blocks but keeps their lines, so the line numbers stay right."""
    return re.sub(r"^ *```.*?^ *```", lambda block: "\n" * block[0].count("\n"), text, flags=re.S | re.M)


def line_of(text, position):
    return text.count("\n", 0, position) + 1


def anchor(heading):
    """The id that GitHub gives to a heading."""
    text = re.sub(r"!?\[([^\]]*)\]\([^)]*\)", r"\1", heading).strip().lower()
    return "".join(c for c in text if c.isalnum() or c in " -_").replace(" ", "-")


def anchors(document):
    found = set()
    repeated = {}
    for heading in re.findall(r"^#+ (.*)$", blank_code_blocks(read(document)), re.M):
        name = anchor(heading)
        count = repeated.get(name, 0)
        repeated[name] = count + 1
        found.add(f"{name}-{count}" if count else name)
    return found


def exists_with_same_case(path):
    """Windows ignores the case of the names, but GitHub does not."""
    while ROOT in path.parents:
        if not path.parent.is_dir() or path.name not in os.listdir(path.parent):
            return False
        path = path.parent
    return path == ROOT


def check_links(document):
    text = blank_code_blocks(read(document))
    for link in re.finditer(r'\]\(([^)\s]+)\)|(?:src|href)="([^"]+)"', text):
        target = link[1] or link[2]
        if re.match(r"[a-z]+:", target):
            continue
        file, _, name = target.partition("#")
        path = Path(os.path.normpath(document.parent / file)) if file else document
        if not exists_with_same_case(path):
            yield line_of(text, link.start()), f"broken link: {target}"
        elif name and path.suffix == ".md" and name not in anchors(path):
            yield line_of(text, link.start()), f"unknown section: {target}"


def check_tables(document):
    text = blank_code_blocks(read(document))
    for table in re.finditer(r"(?:^ *\|.*\n?)+", text, re.M):
        first = line_of(text, table.start())
        rows = [len(re.findall(r"(?<!\\)\|", row)) for row in table[0].splitlines()]
        for number, columns in enumerate(rows):
            if columns != rows[0]:
                yield first + number, "table row with a different number of columns"


def check_images():
    used = "".join(read(document) for document in DOCUMENTS)
    for image in sorted((ROOT / "docs/images").iterdir()):
        if image.name not in used:
            yield f"docs/images/{image.name}: unused image"


def kind(line):
    return re.match(r"\s*(#+|\||```\w*|\d+\.|-|>|<\w+)?", line)[0].strip()


def commands(text):
    for spanish, english in PLACEHOLDERS.items():
        text = text.replace(spanish, english)
    return re.findall(r"```(?:bash|powershell)\n.*?```", text, re.S)


def check_translation():
    spanish, english = read(SPANISH), read(ENGLISH)
    lines = spanish.splitlines(), english.splitlines()
    for number, pair in enumerate(zip(*lines), 1):
        if kind(pair[0]) != kind(pair[1]):
            yield f"README.en.md:{number}: the structure differs from README.md from this line on"
            break
    else:
        if len(lines[0]) != len(lines[1]):
            yield f"README.en.md: {len(lines[1])} lines, but README.md has {len(lines[0])}"
    if commands(spanish) != commands(english):
        yield "README.en.md: its commands are not the ones of README.md"


def main():
    problems = [f"{document.relative_to(ROOT).as_posix()}:{line}: {problem}"
                for document in DOCUMENTS for check in (check_links, check_tables)
                for line, problem in check(document)]
    problems += [*check_images(), *check_translation()]
    print("\n".join(problems) or f"{len(DOCUMENTS)} documents without problems")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
