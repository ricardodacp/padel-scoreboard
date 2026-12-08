#!/usr/bin/env python3
"""Append the BipOS relocation table and the Padel app to its matching .res."""

import argparse
from hashlib import sha256
from pathlib import Path
from struct import pack, unpack_from


BASE_HASH = "b886a0706898b33da36a4c4afe814b0a622b82279b59c3c745076eb6bf01eb26"
LIBBIP_HASH = "c1ee4044c3e1155150e312b6c6af3e2f8b93cdd7bdf2cec1074b099262959139"
COUNT_OFFSET = 32
TABLE_OFFSET = 36
UINT32_SIZE = 4


def build_res(base, libbip, elf):
    if sha256(base).hexdigest() != BASE_HASH:
        raise ValueError("Use the BipOS 0.5.5 b7 1.1.2.05 ENGLISH base .res file linked in the README.")
    if sha256(libbip).hexdigest() != LIBBIP_HASH:
        raise ValueError("Use the LIBBIP relocation table that matches the base .res file.")
    if not elf.startswith(b"\x7fELF\x01\x01") or len(elf) < 52 or unpack_from("<H", elf, 18)[0] != 40:
        raise ValueError("The executable must be a little-endian ARM ELF32 file.")

    # NERES offsets are measured from the end of the resource offset table.
    count = unpack_from("<I", base, COUNT_OFFSET)[0]
    data_offset = TABLE_OFFSET + count * UINT32_SIZE
    data_size = len(base) - data_offset
    return b"".join((
        base[:COUNT_OFFSET],
        pack("<I", count + 2),
        base[TABLE_OFFSET:data_offset],
        pack("<II", data_size, data_size + len(libbip)),
        base[data_offset:],
        libbip,
        elf,
    ))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", type=Path)
    parser.add_argument("libbip", type=Path)
    parser.add_argument("elf", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    try:
        payload = build_res(args.base.read_bytes(), args.libbip.read_bytes(), args.elf.read_bytes())
        with args.output.open("xb") as destination:
            destination.write(payload)
    except (OSError, ValueError) as error:
        parser.exit(1, f"{error}\n")


if __name__ == "__main__":
    main()
