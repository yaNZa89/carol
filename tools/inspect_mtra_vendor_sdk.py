#!/usr/bin/env python3
"""Statically locate MTRA-related strings and inspect selected x86 code windows.

Vendor executables are downloaded by CI into a temporary directory and are
never executed or committed. This tool performs PE32/x86 inspection only.
"""
from __future__ import annotations

import argparse
import json
import struct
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
    b"bone : %d",
    b"Index error",
    b"Begin error",
    b"End error",
    b"Mtra",
)


def analyze(path: Path, windows: list[tuple[int, int]], data_windows_requested: list[tuple[int, int]], call_targets: list[int]) -> dict:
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
                va = image_base + pe.get_rva_from_offset(base + pos)
                strings.setdefault(needle.decode("ascii"), []).append(va)
                start = pos + 1

    md = Cs(CS_ARCH_X86, CS_MODE_32)
    md.detail = True
    executable = []
    for section in pe.sections:
        if section.Characteristics & 0x20000000:
            executable.extend(md.disasm(
                section.get_data(), image_base + section.VirtualAddress
            ))

    targets = {address: name for name, values in strings.items() for address in values}
    xrefs = []
    for index, ins in enumerate(executable):
        for operand in ins.operands:
            if operand.type != X86_OP_IMM or operand.imm not in targets:
                continue
            lo = max(0, index - 16)
            hi = min(len(executable), index + 24)
            xrefs.append({
                "string": targets[operand.imm],
                "string_va": hex(operand.imm),
                "reference_va": hex(ins.address),
                "disassembly": [
                    {"address": hex(x.address), "mnemonic": x.mnemonic, "op_str": x.op_str}
                    for x in executable[lo:hi]
                ],
            })

    pointer_refs = []
    for section in pe.sections:
        raw = section.get_data()
        raw_base = section.PointerToRawData
        executable_section = bool(section.Characteristics & 0x20000000)
        for name, addresses in strings.items():
            for address in addresses:
                needle = struct.pack("<I", address)
                offset = 0
                while True:
                    found = raw.find(needle, offset)
                    if found < 0:
                        break
                    pointer_refs.append({
                        "string": name,
                        "string_va": hex(address),
                        "section": section.Name.rstrip(b"\x00").decode("ascii", errors="replace"),
                        "reference_va": hex(image_base + section.VirtualAddress + found),
                        "raw_offset": hex(raw_base + found),
                        "in_executable_section": executable_section,
                    })
                    offset = found + 1

    call_xrefs = []
    wanted_calls = set(call_targets)
    for index, ins in enumerate(executable):
        if ins.mnemonic != "call" or not ins.operands:
            continue
        operand = ins.operands[0]
        if operand.type != X86_OP_IMM or operand.imm not in wanted_calls:
            continue
        lo = max(0, index - 12)
        hi = min(len(executable), index + 20)
        call_xrefs.append({
            "target_va": hex(operand.imm),
            "call_va": hex(ins.address),
            "caller_context": [
                {"address": hex(x.address), "mnemonic": x.mnemonic, "op_str": x.op_str}
                for x in executable[lo:hi]
            ],
        })

    data_windows = []
    image_bytes = path.read_bytes()
    for start, end in data_windows_requested:
        offset = pe.get_offset_from_rva(start - image_base)
        raw = image_bytes[offset:offset + (end - start)]
        data_windows.append({
            "start_va": hex(start),
            "end_va": hex(end),
            "raw_offset": hex(offset),
            "hex": raw.hex(),
            "ascii": "".join(chr(b) if 32 <= b < 127 else "." for b in raw),
        })

    code_windows = []
    for start, end in windows:
        # Disassemble the explicitly requested VA range directly from its PE
        # section, even when the section lacks IMAGE_SCN_MEM_EXECUTE. Some
        # converter helper code resides in such sections despite direct CALLs.
        rva = start - image_base
        offset = pe.get_offset_from_rva(rva)
        raw = image_bytes[offset:offset + (end - start)]
        instructions = [
            {"address": hex(ins.address), "mnemonic": ins.mnemonic, "op_str": ins.op_str}
            for ins in md.disasm(raw, start)
        ]
        code_windows.append({
            "start_va": hex(start),
            "end_va": hex(end),
            "instruction_count": len(instructions),
            "instructions": instructions,
        })

    return {
        "file": path.name,
        "machine": hex(pe.FILE_HEADER.Machine),
        "image_base": hex(image_base),
        "target_strings": {k: [hex(v) for v in vals] for k, vals in strings.items()},
        "xref_count": len(xrefs),
        "xrefs": xrefs,
        "code_windows": code_windows,
        "data_windows": data_windows,
        "call_xrefs": call_xrefs,
        "pointer_refs": pointer_refs,
        "note": "Static PE32/x86 disassembly only; vendor executables were not run.",
    }


def parse_window(value: str) -> tuple[int, int]:
    try:
        start, end = value.split(":", 1)
        result = (int(start, 0), int(end, 0))
    except (ValueError, TypeError) as exc:
        raise argparse.ArgumentTypeError("window must be START:END, e.g. 0x401000:0x401100") from exc
    if result[0] >= result[1]:
        raise argparse.ArgumentTypeError("window START must be less than END")
    return result


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("executable", type=Path)
    ap.add_argument("--output", type=Path, required=True)
    ap.add_argument("--window", action="append", type=parse_window, default=[])
    ap.add_argument("--data-window", action="append", type=parse_window, default=[])
    ap.add_argument("--call-target", action="append", type=lambda x: int(x, 0), default=[])
    args = ap.parse_args()
    result = analyze(args.executable, args.window, args.data_window, args.call_target)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({
        "file": result["file"],
        "target_strings": result["target_strings"],
        "xref_count": result["xref_count"],
        "code_windows": [
            {"start_va": w["start_va"], "end_va": w["end_va"],
             "instruction_count": w["instruction_count"]}
            for w in result["code_windows"]
        ],
    }, indent=2))


if __name__ == "__main__":
    main()
