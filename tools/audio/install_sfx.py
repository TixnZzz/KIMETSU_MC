"""Install rendered element sounds (sound-effects skill masters) into the mod.

Takes master WAVs named ``<art>_<event>_<nn>.wav`` (event = cast, slash, move, impact,
finisher or form_<1..11>), levels each to its role (docs/audio/SOUND_STYLE_GUIDE.md),
writes mono ogg to assets/kimetsu-eternal-night/sounds/sfx/<art>/ and merges
sounds.json and the en_us subtitles. Entries of other categories are left alone.
An art without a "move" render falls back to the generic dash.

  python tools/audio/install_sfx.py design/audio/breath/render_2 design/audio/bda/render_4 \
      [--ffmpeg PATH]
"""
import argparse
import glob
import io
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sfxlib as L  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'kimetsu-eternal-night')
ABILITY = os.path.join(ROOT, 'src', 'main', 'resources', 'kimetsu-eternal-night', 'ability')
NS = 'kimetsu-eternal-night'

BREATHS = ['thunder', 'wind', 'stone', 'mist', 'serpent', 'sound', 'insect', 'flower', 'love', 'beast', 'sun', 'moon']
DEMONS = ['compass', 'cryo', 'sickle', 'obi', 'emotion', 'spatial', 'bloodfire', 'vector', 'dream']
ARTS = BREATHS + DEMONS

# Loudness target (LUFS-M) per event. Strokes repeat fast, so they sit under cast and impact.
ROLE = {'cast': -15.0, 'slash': -16.5, 'move': -19.0, 'impact': -13.0, 'finisher': -10.0,
        'form': -12.5, 'form_ult': -11.5}

SUBTITLE = {'cast': 'technique begins', 'slash': 'strike', 'move': 'flash step', 'impact': 'hit',
            'finisher': 'finishing blow'}
ART_NAME = {'thunder': 'Thunder', 'wind': 'Wind', 'stone': 'Stone', 'mist': 'Mist', 'serpent': 'Serpent',
            'sound': 'Sound', 'insect': 'Insect', 'flower': 'Flower', 'love': 'Love', 'beast': 'Beast',
            'sun': 'Sun', 'moon': 'Moon', 'compass': 'Destructive Death', 'cryo': 'Ice', 'sickle': 'Blood sickle',
            'obi': 'Obi', 'emotion': 'Emotion art', 'spatial': 'Biwa', 'bloodfire': 'Exploding blood',
            'vector': 'Arrow', 'dream': 'Dream'}

NAME = re.compile(r'^(%s)_(cast|slash|move|impact|finisher|form_(\d+))_(\d+)\.wav$' % '|'.join(ARTS))


def is_ult(art, slot):
    try:
        with open(os.path.join(ABILITY, art, 'form_%d.json' % slot), encoding='utf-8') as f:
            return json.load(f)['values'].get('ult', 0) != 0
    except OSError:
        return False


def collect(folders):
    found = {}
    for folder in folders:
        master = os.path.join(folder, 'master')
        base = master if os.path.isdir(master) else folder
        files = glob.glob(os.path.join(base, '*.wav'))
        if not files:
            raise SystemExit('no WAV masters in ' + base)
        for path in files:
            m = NAME.match(os.path.basename(path))
            if not m:
                print('skipped (name not <art>_<event>_<nn>.wav):', path)
                continue
            found.setdefault((m.group(1), m.group(2)), {})[int(m.group(4))] = path
    return found


def install(found):
    entries = {}
    for (art, event), variants in sorted(found.items()):
        if event.startswith('form_'):
            role = 'form_ult' if is_ult(art, int(event[5:])) else 'form'
        else:
            role = event
        names = []
        for i, n in enumerate(sorted(variants), 1):
            name = event if len(variants) == 1 else '%s_%d' % (event, i)
            x = L.master(L.load(variants[n]), ROLE[role])
            L.save_ogg(os.path.join(ASSETS, 'sounds', 'sfx', art, name + '.ogg'), x, quality=5)
            names.append({'name': '%s:sfx/%s/%s' % (NS, art, name)})
        entries['sfx/%s/%s' % (art, event)] = names
    for art in sorted({a for a, _ in found}):
        if (art, 'move') not in found:
            entries['sfx/%s/move' % art] = [{'name': NS + ':sfx/dash/dash', 'type': 'event'}]
    return entries


def subtitle_key(event_path):
    return 'subtitles.kimetsu.sfx.' + event_path[len('sfx/'):].replace('/', '.')


def merge_sounds(entries):
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path, encoding='utf-8') as f:
        data = json.load(f)
    for key, sounds in entries.items():
        data[key] = {'subtitle': subtitle_key(key), 'sounds': sounds}
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump({k: data[k] for k in sorted(data)}, f, indent=2)
        f.write('\n')


def merge_lang(entries):
    path = os.path.join(ASSETS, 'lang', 'en_us.json')
    raw = io.open(path, encoding='utf-8', newline='').read()
    eol = '\r\n' if '\r\n' in raw else '\n'
    lines = raw.split(eol)
    wanted = {}
    for key in sorted(entries):
        _, art, event = key.split('/')
        what = 'form %s' % event[5:] if event.startswith('form_') else SUBTITLE[event]
        wanted[subtitle_key(key)] = '%s %s' % (ART_NAME[art], what)
    lines = [l for l in lines if not any(l.strip().startswith('"%s"' % k) for k in wanted)]
    last = max(i for i, l in enumerate(lines) if '"subtitles.kimetsu.sfx.' in l)
    if not lines[last].rstrip().endswith(','):
        lines[last] = lines[last].rstrip() + ','
        trailing = ''
    else:
        trailing = ','
    block = ['  %s: %s,' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in wanted.items()]
    if not trailing:
        block[-1] = block[-1][:-1]
    lines[last + 1:last + 1] = block
    text = eol.join(lines)
    json.loads(text)  # fail before writing a broken file
    io.open(path, 'w', encoding='utf-8', newline='').write(text)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('renders', nargs='+')
    ap.add_argument('--ffmpeg', default=os.environ.get('KIMETSU_FFMPEG'))
    args = ap.parse_args()
    if args.ffmpeg:
        L.FFMPEG = args.ffmpeg
    entries = install(collect(args.renders))
    merge_sounds(entries)
    merge_lang(entries)
    arts = sorted({k.split('/')[1] for k in entries})
    print('%d events installed for %d arts: %s' % (len(entries), len(arts), ', '.join(arts)))


if __name__ == '__main__':
    main()
