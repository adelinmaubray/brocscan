#!/usr/bin/env python3

from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[1]
VERSION_FILE = ROOT / "version.xcconfig"
ANDROID_MODULE = ROOT / "androidApp" / "module.yaml"


def load_xcconfig(path: Path) -> dict[str, str]:
    values = {}
    for line in path.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#") or line.startswith("//"):
            continue
        key, separator, value = line.partition("=")
        if separator:
            values[key.strip()] = value.strip()
    return values


def replace_yaml_value(text: str, key: str, value: str, quoted: bool) -> str:
    pattern = re.compile(
        rf"(?m)^([ \t]*{re.escape(key)}:[ \t]*)(?:\"[^\"]*\"|'[^']*'|[^#\r\n]*)([ \t]*)$"
    )
    value = f'"{value}"' if quoted else value
    updated, count = pattern.subn(lambda match: f'{match.group(1)}{value}{match.group(2)}', text)
    if count != 1:
        raise ValueError(f"Expected exactly one {key} setting in {ANDROID_MODULE}, found {count}")
    return updated


def main() -> None:
    versions = load_xcconfig(VERSION_FILE)
    app_version = versions["APP_VERSION"]
    version_code = versions["ANDROID_VERSION_CODE"]
    module = ANDROID_MODULE.read_text()
    module = replace_yaml_value(module, "versionCode", version_code, quoted=False)
    module = replace_yaml_value(module, "versionName", app_version, quoted=True)
    ANDROID_MODULE.write_text(module)


if __name__ == "__main__":
    main()