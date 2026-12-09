"""Copies the 9 Blood Demon Art VFX texture sets from design/vfx-concepts/bda into
the mod and writes their particle JSON (<art>_motif/_shard/_spark/_bit).

Run: python tools/bda/install_bda_vfx.py
"""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'design', 'vfx-concepts', 'bda')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'kimetsu')
TEX = os.path.join(ASSETS, 'textures', 'particle')
PART = os.path.join(ASSETS, 'particles')
ARTS = {'compass': 'needle', 'cryo': 'lotus', 'sickle': 'sickle', 'obi': 'sash', 'emotion': 'mask',
        'spatial': 'door', 'bloodfire': 'burst', 'vector': 'arrow', 'dream': 'eye'}


def write(name, textures):
    with open(os.path.join(PART, name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump({'textures': ['kimetsu:' + t for t in textures]}, fh, indent=2)
        fh.write('\n')


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(PART, exist_ok=True)
    for art, motif in ARTS.items():
        folder = os.path.join(SRC, art, 'textures')
        files = sorted(f for f in os.listdir(folder) if f.endswith('.png'))
        for f in files:
            shutil.copyfile(os.path.join(folder, f), os.path.join(TEX, f))
        write(art + '_motif', ['%s_%s_%d' % (art, motif, i) for i in range(4)])
        write(art + '_shard', ['%s_shard_%d' % (art, i) for i in range(4)])
        write(art + '_spark', [art + '_spark'])
        write(art + '_bit', [art + '_bit'])
        print(art, len(files), 'textures')


if __name__ == '__main__':
    main()
