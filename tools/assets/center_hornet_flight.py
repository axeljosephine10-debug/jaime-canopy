"""Remove the vertical root offset from vinish.dev's Hornet Fly clip; keep its bobbing."""
import json
import struct
import sys

source, destination = sys.argv[1:]
data = bytearray(open(source, 'rb').read())
magic, version, total = struct.unpack_from('<4sII', data)
if magic != b'glTF' or version != 2 or total != len(data):
    raise ValueError('Not a valid GLB 2.0')
length, kind = struct.unpack_from('<II', data, 12)
if kind != 0x4E4F534A:
    raise ValueError('Missing JSON chunk')
model = json.loads(data[20:20 + length])
bin_header = 20 + length
bin_length, bin_kind = struct.unpack_from('<II', data, bin_header)
if bin_kind != 0x004E4942:
    raise ValueError('Missing BIN chunk')
bin_start = bin_header + 8
fly = next(a for a in model['animations'] if a['name'] == 'Fly')
channel = next(c for c in fly['channels'] if c['target']['path'] == 'translation'
               and model['nodes'][c['target']['node']]['name'] == 'Root')
accessor = model['accessors'][fly['samplers'][channel['sampler']]['output']]
view = model['bufferViews'][accessor['bufferView']]
if accessor['type'] != 'VEC3' or accessor['componentType'] != 5126 or 'sparse' in accessor:
    raise ValueError('Unexpected translation format')
stride = view.get('byteStride', 12)
offset = bin_start + view.get('byteOffset', 0) + accessor.get('byteOffset', 0)
root = next(n for n in model['nodes'] if n['name'] == 'Root')['translation'][1]
values = [struct.unpack_from('<f', data, offset + i * stride + 4)[0] for i in range(accessor['count'])]
# Align the middle of the flight bob with the bind pose, leaving its amplitude intact.
correction = (min(values) + max(values)) / 2 - root
for i, y in enumerate(values):
    struct.pack_into('<f', data, offset + i * stride + 4, y - correction)
with open(destination, 'wb') as out:
    out.write(data)
print('Corrected Fly root translation by', correction, 'metres')
