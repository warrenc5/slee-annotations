#!/usr/bin/env python3
"""Inventory + name top-level xsl:template elements in aspect.xslt.

The name attributes assigned here are prefixed per domain
(common-/sbb-/resource-/event-/profile-) so a later split pass can
group templates reliably by name prefix and emit one stylesheet per
category, linked with xsl:include.

Usage:
  name-templates.py show    # print the classification table
  name-templates.py apply   # write name= attributes into aspect.xslt
"""
import re
import sys
import xml.dom.minidom

PATH = (
    "/home/wozza/code/slee-annotations/processor/src/main/resources/"
    "aspect/aspect.xslt"
)

# parameters that identify a domain
EVENT_PARAMS = ["$ANN_EVENTHANDLER"]
PROFILE_PARAMS = ["$ANN_PROFILESPEC"]
RESOURCE_PARAMS = [
    "$ANN_RESOURCEADAPTOR",
    "$TYPE_RESOURCEADAPTORCONTEXT",
    "$ANN_CONFIGPROPERTY",
    "$TYPE_CONFIGPROPERTIES",
    "$TYPE_EXAMPLERESOURCEADAPTORSBBINTERFACE",
    "$TYPE_EXAMPLEACTIVITYCONTEXTINTERFACEFACTORY",
]
SBB_PARAMS = [
    "$ANN_SBB",
    "$TYPE_SBBCONTEXT",
    "$ANN_CHILDRELATION",
    "$ANN_CMPFIELD",
    "$TYPE_EXAMPLESBBLOCALOBJECT",
]

GROUPS = [
    ("event", EVENT_PARAMS),
    ("profile", PROFILE_PARAMS),
    ("resource", RESOURCE_PARAMS),
    ("sbb", SBB_PARAMS),
]


def classify(match, mode):
    """Return the category for a template, or common when ambiguous."""
    if mode:
        return "common"
    domains = set()
    for cat, params in GROUPS:
        if any(p in match for p in params):
            domains.add(cat)
    if len(domains) == 1:
        return domains.pop()
    return "common"


def slug_for(match, mode):
    toks = []
    for m in re.finditer(r"\$(?:ANN|TYPE)_[A-Z0-9]+", match):
        t = m.group(0)[1:].lower().replace("_", "-")
        if t not in toks:
            toks.append(t)
    if toks:
        return "-".join(toks[:3])
    low = match.lower()
    for tok in ["eventhandler", "profilespecref", "profilespect",
                "resourceadaptor", "childrelation", "cmpfield", "sbbref",
                "sbbcontext", "sbb", "tracer", "alarm", "ejb", "timer",
                "activity", "context", "annotation", "method"]:
        if tok in low:
            return tok
    return "node"


def inventory():
    with open(PATH, encoding="utf-8") as f:
        dom = xml.dom.minidom.parseString(f.read())
    root = dom.documentElement

    rows = []
    counts = {}
    for node in root.childNodes:
        if node.nodeType != node.ELEMENT_NODE:
            continue
        if node.tagName != "xsl:template":
            continue
        match = node.getAttribute("match")
        mode = node.getAttribute("mode")
        cat = classify(match, mode)
        slug = mode if mode else slug_for(match, "")
        name = "%s-%s" % (cat, slug)
        counts[name] = counts.get(name, 0) + 1
        if counts[name] > 1:
            name = "%s-%d" % (name, counts[name])
        rows.append((name, mode, match[:96]))
    return rows


def apply():
    names = [name for name, _, _ in inventory()]
    with open(PATH, encoding="utf-8") as f:
        content = f.read()

    # match every top-level template opening tag (indented exactly 4
    # spaces); assign names positionally so document order and the
    # inventory stay aligned. Openings that already carry a name are
    # left untouched but still consume their inventory name.
    pattern = re.compile(r"^    <xsl:template\b", re.M)
    it = enumerate(names)

    # spans of XML comments - the commented-out template block must not
    # consume a name
    comment_spans = [
        (m.start(), m.end())
        for m in re.finditer(r"<!--.*?-->", content, re.S)
    ]

    def in_comment(pos):
        return any(start <= pos < end for start, end in comment_spans)

    def repl(m):
        if in_comment(m.start()):
            return m.group(0)
        idx, name = next(it)
        opening = m.group(0)
        # already named inline? leave as-is
        line = content[m.start():content.index(">", m.start())]
        if re.search(r"\sname=", line):
            return opening
        return '%s name="%s"' % (opening, name)

    new_content = pattern.sub(repl, content)
    with open(PATH, "w", encoding="utf-8") as f:
        f.write(new_content)
    print("named %d templates" % len(names))


def show():
    for name, mode, match in inventory():
        print("%-48s mode=%-32s %s" % (name, mode or "-", match))


if __name__ == "__main__":
    action = sys.argv[1] if len(sys.argv) > 1 else "show"
    if action == "apply":
        apply()
    else:
        show()