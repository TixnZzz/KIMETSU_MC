"""Copies the 12 breathing VFX texture sets from design/vfx-concepts into the mod
and writes their particle JSON (ModParticles.BREATH_*).

Run: python tools/breath/install_vfx_assets.py
"""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'design', 'vfx-concepts')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'kimetsu')
TEX = os.path.join(ASSETS, 'textures', 'particle')
PART = os.path.join(ASSETS, 'particles')
ARTS = ['thunder', 'wind', 'stone', 'mist', 'serpent', 'sound', 'insect', 'flower', 'love', 'beast', 'sun', 'moon']
EXTRA = {'thunder': 'thunder_flare', 'stone': 'stone_crack', 'beast': 'beast_swirl'}


def write(name, textures):
    with open(os.path.join(PART, name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump({'textures': ['kimetsu:' + t for t in textures]}, fh, indent=2)
        fh.write('\n')


def main():
    manifest = json.load(open(os.path.join(SRC, 'manifest.json'), encoding='utf-8'))
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(PART, exist_ok=True)
    for art in ARTS:
        entry = manifest[art]
        folder = os.path.join(SRC, 'breath', art, 'textures')
        for f in entry['files']:
            shutil.copyfile(os.path.join(folder, f), os.path.join(TEX, f))
        motif = entry['motif']
        write(art + '_motif', ['%s_%s_%d' % (art, motif, i) for i in range(4)])
        write(art + '_shard', ['%s_shard_%d' % (art, i) for i in range(4)])
        write(art + '_spark', [art + '_spark'])
        write(art + '_bit', [art + '_bit'])
        if art in EXTRA:
            write(art + '_extra', [EXTRA[art]])
        print(art, len(entry['files']), 'textures')


if __name__ == '__main__':
    main()
