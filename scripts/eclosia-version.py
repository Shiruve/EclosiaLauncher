import argparse
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
FILE = ROOT / "version.properties"


def version_values(text):
    values = dict(line.split("=", 1) for line in text.splitlines() if "=" in line)
    base = values["base"]
    build = int(values["build"])
    if not re.fullmatch(r"\d+\.\d+\.\d+", base) or not 1 <= build <= 999999:
        raise ValueError("Invalid Eclosia version")
    return base, build


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--next", action="store_true", help="One increment per new user prompt delivery")
    parser.add_argument("--check-tag")
    args = parser.parse_args()
    base, build = version_values(FILE.read_text(encoding="utf-8"))
    if args.next:
        build += 1
        version_values(f"base={base}\nbuild={build}\n")
        FILE.write_text(f"base={base}\nbuild={build}\n", encoding="utf-8")
    version = f"a{base}-{build:02d}"
    if args.check_tag and args.check_tag != version:
        parser.error(f"Tag {args.check_tag} does not match {version}")
    print(version)


if __name__ == "__main__":
    main()
