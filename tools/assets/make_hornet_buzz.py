"""Make the mono, crossfaded hornet loop from the decoded 44.1 kHz recording.

Decode the credited source first:
  ffmpeg -i source.mp3 -ss 0.15 -t 1.8 -ac 1 -ar 44100 -c:a pcm_f32le trim.wav
Then run this script and encode the resulting WAV as Ogg Vorbis.
"""
import sys
import numpy as np
from scipy.io import wavfile

rate, samples = wavfile.read(sys.argv[1])
if rate != 44100 or samples.ndim != 1:
    raise ValueError('Expected mono 44.1 kHz input')
samples = samples.astype(np.float32)
count = int(rate * .24)
if len(samples) <= count * 2:
    raise ValueError('Input too short')
fade = np.linspace(0, 1, count, dtype=np.float32)
blend = samples[-count:] * (1 - fade) + samples[:count] * fade
loop = np.concatenate((samples[count:-count], blend))
loop *= .8 / max(float(np.max(np.abs(loop))), 1e-6)
wavfile.write(sys.argv[2], rate, loop)
