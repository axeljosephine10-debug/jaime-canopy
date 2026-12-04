#!/usr/bin/env python3
"""Prepare 256px deferred texture layers without modifying the source assets.

Requires Pillow and NumPy. JSON records model, texture, UV and sampler provenance;
rendering integration must still supply per-material factors and transformations.
"""
from __future__ import annotations

import argparse
import base64
import hashlib
import io
import json
from pathlib import Path
import struct
from urllib.parse import unquote

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "game-assets/src/main/assets"
SIZE = 256


def gltf_document(path):
    data = path.read_bytes()
    if path.suffix.lower() == ".gltf":
        return json.loads(data), None
    if data[:4] != b"glTF" or struct.unpack_from("<I", data, 4)[0] != 2:
        raise ValueError(f"Unsupported GLB: {path}")
    length, kind = struct.unpack_from("<II", data, 12)
    if kind != 0x4E4F534A:
        raise ValueError(f"Missing GLB JSON chunk: {path}")
    document = json.loads(data[20:20 + length])
    pos = 20 + length
    if pos + 8 > len(data):
        return document, None
    length, kind = struct.unpack_from("<II", data, pos)
    if kind != 0x004E4942:
        raise ValueError(f"Unsupported GLB binary chunk: {path}")
    return document, data[pos + 8:pos + 8 + length]


def image_bytes(model, document, binary, image_index):
    image = document["images"][image_index]
    uri = image.get("uri")
    relative = model.relative_to(ASSETS).as_posix()
    if uri and uri.startswith("data:"):
        header, payload = uri.split(",", 1)
        if ";base64" not in header:
            raise ValueError(f"Unsupported non-base64 data URI in {model}")
        return f"{relative}#image={image_index}", base64.b64decode(payload)
    if uri:
        path = (model.parent / unquote(uri)).resolve()
        if not path.is_relative_to(ASSETS.resolve()):
            raise ValueError(f"Image outside asset tree: {path}")
        return path.relative_to(ASSETS.resolve()).as_posix(), path.read_bytes()
    view = document["bufferViews"][image["bufferView"]]
    if binary is None or view.get("buffer", 0) != 0:
        raise ValueError(f"Unsupported image buffer in {model}")
    start = view.get("byteOffset", 0)
    return f"{relative}#image={image_index}", binary[start:start + view["byteLength"]]


def texture_slots(material):
    pbr = material.get("pbrMetallicRoughness", {})
    for key, role in (("baseColorTexture", "color"), ("metallicRoughnessTexture", "data")):
        if key in pbr:
            yield key, role, pbr[key]
    for key, role in (("normalTexture", "normal"), ("occlusionTexture", "data"),
                      ("emissiveTexture", "color")):
        if key in material:
            yield key, role, material[key]


def standalone_role(path):
    name = path.name.lower()
    if "normal" in name or "nor_gl" in name:
        return "normal"
    if "rough" in name or "metal" in name or "occlusion" in name:
        return "data"
    return "color"


def resize_float(channel):
    return np.asarray(Image.fromarray(channel.astype(np.float32), mode="F").resize(
        (SIZE, SIZE), Image.Resampling.LANCZOS), dtype=np.float32)


def make_layer(source, role):
    with Image.open(io.BytesIO(source)) as source_image:
        rgba = np.asarray(source_image.convert("RGBA"), dtype=np.float32) / 255.0
    alpha = np.clip(resize_float(rgba[:, :, 3]), 0, 1)
    if role == "color":
        rgb = rgba[:, :, :3]
        linear = np.where(rgb <= .04045, rgb / 12.92, ((rgb + .055) / 1.055) ** 2.4)
        premultiplied = linear * rgba[:, :, 3:4]
        filtered = np.stack([resize_float(premultiplied[:, :, c]) for c in range(3)], axis=-1)
        filtered = np.clip(filtered, 0, None) / np.maximum(alpha[:, :, None], 1e-8)
        filtered = np.clip(filtered, 0, 1)
        rgb = np.where(filtered <= .0031308, 12.92 * filtered,
                       1.055 * np.power(filtered, 1 / 2.4) - .055)
    else:
        rgb = np.stack([resize_float(rgba[:, :, c]) for c in range(3)], axis=-1)
        if role == "normal":
            normals = rgb * 2 - 1
            length = np.linalg.norm(normals, axis=-1, keepdims=True)
            normals = np.where(length > 1e-8, normals / np.maximum(length, 1e-8), [0, 0, 1])
            rgb = normals * .5 + .5
    output = np.concatenate((np.clip(rgb, 0, 1), alpha[:, :, None]), axis=-1)
    image = Image.fromarray(np.rint(output * 255).astype(np.uint8), mode="RGBA")
    result = io.BytesIO()
    image.save(result, format="PNG", optimize=False, compress_level=9)
    return result.getvalue()


def pixel_fingerprints(source):
    """Identify decoded images even when a model loader gives them a generic asset key."""
    with Image.open(io.BytesIO(source)) as source_image:
        rgba = np.asarray(source_image.convert("RGBA"), dtype=np.uint8)
    height, width = rgba.shape[:2]
    prefix = struct.pack(">II", width, height)
    xs = ((np.arange(8) * 2 + 1) * width // 16).clip(0, width - 1)
    ys = ((np.arange(8) * 2 + 1) * height // 16).clip(0, height - 1)
    samples = rgba[ys[:, None], xs[None, :], :].tobytes().hex()
    flipped_samples = rgba[::-1][ys[:, None], xs[None, :], :].tobytes().hex()
    return (hashlib.sha256(prefix + rgba.tobytes()).hexdigest(),
            hashlib.sha256(prefix + rgba[::-1].tobytes()).hexdigest(),
            width, height, samples, flipped_samples)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=ASSETS / "DeferredTextures")
    args = parser.parse_args()
    layers = {}
    models = []
    for path in sorted((ASSETS / "Textures").rglob("*")):
        if path.suffix.lower() not in (".png", ".jpg", ".jpeg") or "Mining" in path.parts:
            continue
        key = path.relative_to(ASSETS).as_posix()
        role = standalone_role(path)
        layers[(role, key)] = path.read_bytes()
    for model in sorted((ASSETS / "Models").rglob("*")):
        if model.suffix.lower() not in (".gltf", ".glb"):
            continue
        document, binary = gltf_document(model)
        entry = {"asset": model.relative_to(ASSETS).as_posix(), "materials": []}
        for number, material in enumerate(document.get("materials", [])):
            slots = {}
            for name, role, texture_ref in texture_slots(material):
                texture = document["textures"][texture_ref["index"]]
                source_index = texture.get("source")
                if source_index is None:
                    raise ValueError(f"Unsupported texture source in {model}: {texture}")
                source, contents = image_bytes(model, document, binary, source_index)
                layers[(role, source)] = contents
                sampler_index = texture.get("sampler")
                slots[name] = {"role": role, "source": source, "texCoord": texture_ref.get("texCoord", 0),
                               "extensions": texture_ref.get("extensions", {}),
                               "sampler": document.get("samplers", [])[sampler_index]
                               if sampler_index is not None else {}}
            entry["materials"].append({"index": number, "name": material.get("name", ""),
                                       "alphaMode": material.get("alphaMode", "OPAQUE"),
                                       "alphaCutoff": material.get("alphaCutoff", .5),
                                       "doubleSided": material.get("doubleSided", False),
                                       "parameters": material, "slots": slots})
        models.append(entry)
    args.output.mkdir(parents=True, exist_ok=True)
    manifest = {"size": SIZE, "format": "RGBA8", "layers": {}, "models": models}
    for role in ("color", "normal", "data"):
        manifest["layers"][role] = []
        for index, ((_, source), contents) in enumerate(sorted((k, v) for k, v in layers.items() if k[0] == role)):
            name = role + "/" + hashlib.sha256(source.encode("utf-8")).hexdigest()[:20] + ".png"
            output = args.output / name
            output.parent.mkdir(parents=True, exist_ok=True)
            output.write_bytes(make_layer(contents, role))
            rgba, rgba_flipped, width, height, samples, samples_flipped = pixel_fingerprints(contents)
            manifest["layers"][role].append({"index": index, "source": source, "file": name,
                                               "sha256": hashlib.sha256(contents).hexdigest(),
                                               "rgba": rgba, "rgbaFlipped": rgba_flipped,
                                               "width": width, "height": height,
                                               "samples": samples, "samplesFlipped": samples_flipped})
    (args.output / "manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n")
    properties = ["# Generated by prepare_deferred_texture_layers.py", f"size={SIZE}"]
    for role, entries in manifest["layers"].items():
        properties.append(f"{role}.count={len(entries)}")
        for entry in entries:
            properties.append(f"{role}.{entry['index']}.file={entry['file']}")
            properties.append(f"{role}.{entry['index']}.source={entry['source']}")
            properties.append(f"{role}.{entry['index']}.rgba={entry['rgba']}")
            properties.append(f"{role}.{entry['index']}.rgbaFlipped={entry['rgbaFlipped']}")
            for name in ("width", "height", "samples", "samplesFlipped"):
                properties.append(f"{role}.{entry['index']}.{name}={entry[name]}")
    (args.output / "manifest.properties").write_text("\n".join(properties) + "\n", encoding="utf-8")
    print("Prepared " + ", ".join(f"{role}={len(items)}" for role, items in manifest["layers"].items())
          + f" layers across {len(models)} models; original assets unchanged")


if __name__ == "__main__":
    main()
