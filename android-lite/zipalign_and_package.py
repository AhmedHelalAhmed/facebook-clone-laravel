#!/usr/bin/env python3
"""
Merges base.apk (compiled by aapt2) + classes.dex (compiled by smali)
into an unsigned APK where:
  - resources.arsc and PNGs are stored uncompressed (ZIP_STORED)
  - classes.dex, AndroidManifest.xml, assets, XMLs are deflated (ZIP_DEFLATED)
  - Every ZIP_STORED entry's raw data offset is strictly 4-byte aligned (zipalign -p 4),
    satisfying Android 11-15 (targetSdkVersion 34) R+ PackageInstaller rules.
"""
import struct
import sys
import zlib
import zipfile


def build_aligned_zip(base_apk_path: str, classes_dex_path: str, out_unsigned_path: str) -> None:
    entries = []
    with zipfile.ZipFile(base_apk_path, "r") as zin:
        for info in zin.infolist():
            if info.filename.startswith("META-INF/"):
                continue
            data = zin.read(info.filename)
            is_stored = (
                info.filename == "resources.arsc"
                or info.filename.endswith(".png")
                or info.compress_type == zipfile.ZIP_STORED
            )
            entries.append((info.filename, data, is_stored))

    with open(classes_dex_path, "rb") as fdex:
        dex_bytes = fdex.read()

    # Put resources.arsc first so its 4-byte alignment is guaranteed from offset 0
    entries.sort(key=lambda e: (0 if e[0] == "resources.arsc" else (1 if e[0] == "AndroidManifest.xml" else 2), e[0]))
    entries.append(("classes.dex", dex_bytes, False))

    local_chunks = []
    central_chunks = []
    offset = 0

    for name_str, raw_data, store_uncompressed in entries:
        name_bytes = name_str.encode("utf-8")
        crc = zlib.crc32(raw_data) & 0xFFFFFFFF
        uncomp_size = len(raw_data)

        if store_uncompressed:
            method = 0  # STORED
            comp_data = raw_data
            # Local header without extra is 30 + len(name_bytes).
            # Pad extra field so (offset + 30 + len(name_bytes) + len(extra)) % 4 == 0
            base_end = offset + 30 + len(name_bytes)
            pad_len = (4 - (base_end % 4)) % 4
            extra = b"\x00" * pad_len
        else:
            method = 8  # DEFLATED
            compressor = zlib.compressobj(9, zlib.DEFLATED, -zlib.MAX_WBITS)
            comp_data = compressor.compress(raw_data) + compressor.flush()
            extra = b""

        comp_size = len(comp_data)
        dos_time = 0x0000
        dos_date = 0x5421  # 2022-01-01 deterministic timestamp

        local_header = struct.pack(
            "<4sHHHHHIIIHH",
            b"PK\x03\x04",
            20,          # version needed
            0,           # flags
            method,
            dos_time,
            dos_date,
            crc,
            comp_size,
            uncomp_size,
            len(name_bytes),
            len(extra),
        )

        data_offset = offset + len(local_header) + len(name_bytes) + len(extra)
        if store_uncompressed:
            assert data_offset % 4 == 0, f"Alignment error on {name_str}: {data_offset}"

        chunk = local_header + name_bytes + extra + comp_data
        local_chunks.append(chunk)

        central_header = struct.pack(
            "<4sHHHHHHIIIHHHHHII",
            b"PK\x01\x02",
            20,          # version made by
            20,          # version needed
            0,           # flags
            method,
            dos_time,
            dos_date,
            crc,
            comp_size,
            uncomp_size,
            len(name_bytes),
            0,           # central extra len
            0,           # comment len
            0,           # disk start
            0,           # internal attr
            0,           # external attr
            offset,      # relative offset of local header
        )
        central_chunks.append(central_header + name_bytes)
        offset += len(chunk)

    central_dir_offset = offset
    central_dir_bytes = b"".join(central_chunks)
    eocd = struct.pack(
        "<4sHHHHIIH",
        b"PK\x05\x06",
        0,
        0,
        len(entries),
        len(entries),
        len(central_dir_bytes),
        central_dir_offset,
        0,
    )

    with open(out_unsigned_path, "wb") as fout:
        for ch in local_chunks:
            fout.write(ch)
        fout.write(central_dir_bytes)
        fout.write(eocd)

    print(f"Packaged & 4-byte zipaligned unsigned APK: {out_unsigned_path} ({central_dir_offset + len(central_dir_bytes) + len(eocd)} bytes)")


if __name__ == "__main__":
    build_aligned_zip(sys.argv[1], sys.argv[2], sys.argv[3])
