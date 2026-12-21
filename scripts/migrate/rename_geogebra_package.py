#!/usr/bin/env python3
"""将复制进来的 GeoGebra 源码包名 org.geogebra 统一迁移为 com.bingbaihanji.geo。

处理范围：
1. 目录迁移：src/main/{java,resources}/org/geogebra -> src/main/{java,resources}/com/bingbaihanji/geo
2. 文本替换（按字节替换，保留原换行符）：
   - "org.geogebra" -> "com.bingbaihanji.geo"（package/import/全限定名/ResourceBundle 基名/反射字符串）
   - "org/geogebra" -> "com/bingbaihanji/geo"（资源路径字符串）
不修改 com.himamis.retex.*、edu.uci.ics.jung.*、javagiac.*、org.apache.* 等第三方包。
脚本可重复执行（幂等）。
"""

from pathlib import Path
import shutil
import sys

REPO_ROOT = Path(__file__).resolve().parents[2]

MODULES = [
    "geogebra-canvas-base",
    "geogebra-renderer-base",
    "geogebra-keyboard-base",
    "geogebra-editor-base",
    "geogebra-common",
    "geogebra-common-jre",
    "geogebra-giac-jni",
    "geogebra-canvas-desktop",
    "geogebra-renderer-desktop",
]

TEXT_SUFFIXES = {".java", ".properties", ".xml", ".css", ".fxml", ".txt", ".json"}

OLD_DOT = b"org.geogebra"
NEW_DOT = b"com.bingbaihanji.geo"
OLD_SLASH = b"org/geogebra"
NEW_SLASH = b"com/bingbaihanji/geo"


def move_package_dirs(root: Path) -> int:
    moved = 0
    candidates = [
        p for p in root.rglob("geogebra")
        if p.is_dir() and p.parent.name == "org"
    ]
    for path in sorted(candidates, key=lambda d: len(d.parts), reverse=True):
        org_dir = path.parent
        base = org_dir.parent
        target_parent = base / "com" / "bingbaihanji"
        target = target_parent / "geo"
        target_parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            for child in path.iterdir():
                dest = target / child.name
                if dest.exists():
                    raise RuntimeError(f"目标已存在，拒绝覆盖: {dest}")
                shutil.move(str(child), str(dest))
            path.rmdir()
        else:
            shutil.move(str(path), str(target))
        try:
            org_dir.rmdir()
        except OSError:
            pass
        moved += 1
    return moved


def replace_in_text_files(root: Path) -> int:
    changed = 0
    for f in root.rglob("*"):
        if f.is_file() and f.suffix.lower() in TEXT_SUFFIXES:
            data = f.read_bytes()
            new = data.replace(OLD_DOT, NEW_DOT).replace(OLD_SLASH, NEW_SLASH)
            if new != data:
                f.write_bytes(new)
                changed += 1
    return changed


def main() -> int:
    total_dirs = 0
    total_files = 0
    for module in MODULES:
        root = REPO_ROOT / module
        if not root.is_dir():
            print(f"跳过不存在的模块: {module}")
            continue
        dirs = move_package_dirs(root)
        files = replace_in_text_files(root)
        print(f"{module}: 迁移包目录 {dirs} 个，修改文本文件 {files} 个")
        total_dirs += dirs
        total_files += files
    print(f"完成：包目录 {total_dirs} 个，文本文件 {total_files} 个")
    return 0


if __name__ == "__main__":
    sys.exit(main())
