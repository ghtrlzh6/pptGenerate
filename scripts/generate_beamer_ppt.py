"""Generate the project presentation PPTX.

This Python entry point delegates the editable PPTX construction to the local
presentation runtime used by Codex. It keeps the requested "py generate" workflow
while preserving editable PowerPoint text and shapes.
"""

from __future__ import annotations

import os
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
NODE = Path(os.environ.get("CODEX_NODE", r"C:\Users\lenovo\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe"))
NODE_MODULES = Path(os.environ.get("CODEX_NODE_MODULES", r"C:\Users\lenovo\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\node_modules"))
GENERATOR = ROOT / "scripts" / "generate_beamer_ppt.mjs"
OUTPUT = ROOT / "outputs" / "ppt-outline-generate-beamer.pptx"


def main() -> int:
    env = os.environ.copy()
    env["NODE_PATH"] = str(NODE_MODULES)
    env.setdefault("PPT_OUTPUT", str(OUTPUT))

    command = [str(NODE), str(GENERATOR)]
    result = subprocess.run(command, cwd=str(ROOT), env=env, text=True)
    return result.returncode


if __name__ == "__main__":
    raise SystemExit(main())
