#!/usr/bin/env python3
"""Split processor/src/main/resources/aspect/aspect.xslt into
per-category stylesheets (common/sbb/resource/profile/event) based on
the `name` attribute prefix assigned by tools/name-templates.py.

Text-based line splitting only: template bodies are moved verbatim so
that xsl:text whitespace feeds the generated .aj output byte-identically.

Usage: split-aspect.py [--apply] [source.xslt]   (default: resources/aspect/aspect.xslt)
"""
import re
import sys
from collections import OrderedDict
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "processor/src/main/resources"
_args = [a for a in sys.argv[1:] if not a.startswith("--")]
MASTER = Path(_args[0]) if _args else RES / "aspect/aspect.xslt"

START = re.compile(r'^    <xsl:template\b')
NAMED = re.compile(r'^    <xsl:template\b[^>]*\bname="([a-z]+)-')
END = "    </xsl:template>"
CLOSE = "</xsl:stylesheet>"

PARTS = ["common", "sbb", "resource", "profile", "event"]

HEADER_TMPL = """<?xml version="1.0" encoding="UTF-8"?>
<!--
  {comment}
  Split out of aspect/aspect.xslt by tools/split-aspect.py; included
  (once) by the master stylesheet aspect/aspect.xslt.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
"""

MASTER_TMPL = """<?xml version="1.0" encoding="UTF-8"?>
<!--
  Master aspect stylesheet: composes the shared parameter files and the
  per-category aspect stylesheets. Split apart by tools/split-aspect.py.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:include href="resource:common/common-annotation.xslt"/>
    <xsl:include href="resource:common/common-slee-types.xslt"/>
    <xsl:include href="resource:common/common-ajc.xslt"/>
    <xsl:include href="resource:aspect/common-aspect.xslt"/>
    <xsl:include href="resource:aspect/sbb-aspect.xslt"/>
    <xsl:include href="resource:aspect/resource-aspect.xslt"/>
    <xsl:include href="resource:aspect/profile-aspect.xslt"/>
    <xsl:include href="resource:aspect/event-aspect.xslt"/>

</xsl:stylesheet>
"""


def main():
    apply = "--apply" in sys.argv
    lines = MASTER.read_text().split("\n")

    # Header region: everything up to the first top-level template block.
    first_tpl = next(i for i, l in enumerate(lines) if START.match(l))
    header = lines[:first_tpl]

    # Locate top-level named template blocks. The commented-out template
    # block (~line 144) has no name= attribute so it cannot match NAMED.
    blocks = []  # (category, [lines])
    pending = []  # free lines between blocks
    i = first_tpl
    while i < len(lines):
        line = lines[i]
        m = NAMED.match(line) if START.match(line) else None
        if m:
            cat = m.group(1)
            if cat not in PARTS:
                sys.exit(f"unknown category {cat!r} at line {i+1}")
            block = pending + [line]
            pending = []
            i += 1
            while i < len(lines):
                block.append(lines[i])
                if lines[i].rstrip() == END:
                    i += 1
                    break
                i += 1
            blocks.append((cat, block))
            continue
        pending.append(line)
        i += 1

    counts = OrderedDict((p, 0) for p in PARTS)
    for cat, _ in blocks:
        counts[cat] += 1
    print(f"found {len(blocks)} named template blocks: {dict(counts)}")

    if apply:
        parts_dir = RES / "aspect"
        for cat in PARTS:
            body = [l for c, b in blocks if c == cat for l in b]
            out = [HEADER_TMPL.format(comment=f"{cat} aspect templates.")]
            out += body
            # drop trailing blank line before close
            while out and out[-1] == "":
                out.pop()
            out.append("")
            out.append(CLOSE)
            path = parts_dir / f"{cat}-aspect.xslt"
            path.write_text("\n".join(out) + "\n")
            print(f"wrote {path.relative_to(RES.parent)} ({len(body)} lines of body)")
        master = MASTER_TMPL
        (RES / "aspect/aspect.xslt").write_text(master)
        # put header content (output/strip-space/keys/param) into common-aspect;
        # the xsl:include lines stay in the master only, to include common/*
        # parameter files exactly once.
        inner = header[2:]  # drop <?xml?> line and the original stylesheet open line
        inner = [l for l in inner if "xsl:include" not in l]
        while inner and not inner[0].strip():
            inner.pop(0)
        while inner and not inner[-1].strip():
            inner.pop()
        common_path = RES / "aspect/common-aspect.xslt"
        common = common_path.read_text().split("\n")
        open_idx = next(i for i, l in enumerate(common) if l.startswith("<xsl:stylesheet"))
        common[open_idx + 1:open_idx + 1] = [""] + inner
        common_path.write_text("\n".join(common) + "\n")
        print("rewrote master aspect.xslt as includes-only")


if __name__ == "__main__":
    main()