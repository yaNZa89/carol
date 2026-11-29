#!/usr/bin/env python3
"""Locate code references to MTRA-related strings in the archived vendor converter.

The SDK executable is downloaded by CI into a temporary directory and is never
executed or committed. This tool performs static PE32/x86 inspection only.
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

import pefile
from capstone import Cs, CS_ARCH_X86, CS_MODE_32
from capstone.x86 import X86_OP_IMM


TARGETS = (
    b"segment format",
    b"Keyframe overflow",
    b"tra read error",
    b"MTRA could not be created",
    b"MTRA file conversion failed",
    b"Converting TRA files to MTRA",
)


def analyze(path: Path) -> dict:
    pe = pefile.PE(str(path), fast_load=True)
    image_base = pe.OPTIONAL_HEADER.ImageBase
    strings: dict[str, list[int]] = {}
    for section in pe.sections:
        raw = section.get_data()
        base = section.PointerToRawData
        for needle in TARGETS:
            start = 0
            while True:
                pos = raw.find(needle, start)
                if pos < 0:
                    break
                file_offset = base + pos
                rva = pe.get_rva_from_offset(file_offset)
                va = image_base + rva
                strings.setdefault(needle.decode("ascii"), []).append(va)
                start = pos + 1

    md = Cs(CS_ARCH_X86, CS_MODE_32)
    md.detail = True
    executable = []
    for section in pe.sections:
        if section.Characteristics & 0x20000000:  # IMAGE_SCN_MEM_EXECUTE
            executable.append((image_base + section.VirtualAddress, section.get_data()))

    xrefs = []
    for name, addresses in strings.items():
        for target in addresses:
            for base_va, code in executable:
                instructions = list(md.disasm(code, base_va))
                for index, ins in enumerate(instructions):
                    if any(op.type == X86_OP_IMM and op.imm == target for op in ins.operands):
                        lo = max(0, index - 12)
                        hi = min(len(instructions), index + 18)
                        xrefs.append({
                            "string": name,
                            "string_va": hex(target),
                            "reference_va": hex(ins.address),
                            "disassembly": [
                                {"address": hex(x.address), "mnemonic": x.mnemonic, "op_str": x.op_str}
                                for x in instructions[lo:hi]
                            ],
                        })
    return {
        "file": path.name,
        "machine": hex(pe.FILE_HEADER.Machine),
        "image_base": hex(image_base),
        "target_strings": {k: [hex(v) for v in vals] for k, vals in strings.items()},
        "xrefs": xrefs,
        "note": "Static PE32 disassembly only; the vendor executable was not run.",
    }


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("executable", type=Path)
    ap.add_argument("--output", type=Path, required=True)
    args = ap.parse_args()
    result = analyze(args.executable)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({
        "file": result["file"],
        "target_strings": result["target_strings"],
        "xref_count": len(result["xrefs"]),
    }, indent=2))


if __name__ == "__main__":
    main()
