#!/usr/bin/env python3
"""Extract one CC0 Pachira Aquatica leaf component into Jaime's Canopy's batched mesh format."""
import collections
import json
from pathlib import Path
import struct
import sys
import numpy as np

source, destination = map(Path, sys.argv[1:3])
doc = json.loads((source / 'model.gltf').read_text())
data = (source / 'pachira_aquatica_01.bin').read_bytes()

def accessor(index):
    entry = doc['accessors'][index]
    view = doc['bufferViews'][entry['bufferView']]
    dtype = np.dtype({5123: '<u2', 5125: '<u4', 5126: '<f4'}[entry['componentType']])
    count = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3}[entry['type']]
    return np.ndarray((entry['count'], count), dtype=dtype, buffer=data,
                      offset=view.get('byteOffset', 0) + entry.get('byteOffset', 0),
                      strides=(view.get('byteStride', count * dtype.itemsize), dtype.itemsize)).copy()

primitive = doc['meshes'][5]['primitives'][0]
positions = accessor(primitive['attributes']['POSITION'])
normals = accessor(primitive['attributes']['NORMAL'])
uvs = accessor(primitive['attributes']['TEXCOORD_0'])
triangles = accessor(primitive['indices']).reshape(-1, 3)
parents = list(range(len(positions)))
def root(value):
    while parents[value] != value:
        parents[value] = parents[parents[value]]
        value = parents[value]
    return value
for a, b, c in triangles:
    ra = root(int(a))
    parents[root(int(b))] = ra
    parents[root(int(c))] = ra
# Select a known, mostly horizontal complete leaf rosette from the small variant.
component = root(2260)
selected = np.array([i for i in range(len(positions)) if root(i) == component])
faces = triangles[np.isin(triangles, selected).all(axis=1)]
if len(selected) != 338 or len(faces) != 519:
    raise SystemExit('Unexpected source mesh; refusing to extract')
remap = {int(old): new for new, old in enumerate(selected)}
faces = np.array([[remap[int(i)] for i in face] for face in faces], dtype=np.int32)
pos = positions[selected].astype(np.float64)
pos -= (pos.min(axis=0) + pos.max(axis=0)) / 2
norm = normals[selected].astype(np.float64)
norm /= np.linalg.norm(norm, axis=1)[:, None]
uv = uvs[selected].astype(np.float64)
tan = np.zeros_like(pos)
bitan = np.zeros_like(pos)
for i, j, k in faces:
    a, b = pos[j] - pos[i], pos[k] - pos[i]
    u, v = uv[j] - uv[i], uv[k] - uv[i]
    det = u[0] * v[1] - u[1] * v[0]
    if abs(det) < 1e-10:
        continue
    t = (a * v[1] - b * u[1]) / det
    bt = (b * u[0] - a * v[0]) / det
    for vertex in (i, j, k):
        tan[vertex] += t
        bitan[vertex] += bt
for i in range(len(tan)):
    tan[i] -= norm[i] * np.dot(norm[i], tan[i])
    length = np.linalg.norm(tan[i])
    if length < 1e-8:
        axis = np.array([1., 0., 0.]) if abs(norm[i, 0]) < .9 else np.array([0., 1., 0.])
        tan[i] = np.cross(axis, norm[i])
        length = np.linalg.norm(tan[i])
    tan[i] /= length
handedness = np.where(np.sum(np.cross(norm, tan) * bitan, axis=1) < 0, -1., 1.)
with destination.open('wb') as out:
    out.write(struct.pack('>4sII', b'TSP1', len(pos), faces.size))
    for i in range(len(pos)):
        out.write(struct.pack('>12f', *pos[i], *norm[i], *tan[i], handedness[i], *uv[i]))
    for idx in faces.flat:
        out.write(struct.pack('>I', int(idx)))
print('extracted', len(pos), 'vertices,', len(faces), 'triangles')
