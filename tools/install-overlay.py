#!/usr/bin/env python3
"""Install the native hook after applyAllPatches. Fail closed on upstream changes."""
import argparse
import pathlib
import re
import shutil

MARKER = 'AstraMC native tick metrics'
CALL = re.compile(r'(?m)^([ \t]*)this\.tickRegion\(tickCount, tickStart, scheduledEnd\);[ \t]*$')

def patch(text):
    if MARKER in text:
        raise ValueError('Overlay already applied; use a clean checkout')
    def replacement(match):
        i = match[1]
        return '\n'.join(i + line for line in [
            '// ' + MARKER,
            'final long astraTickStarted = dev.astramc.core.NativeHooks.beginTick();',
            'try {',
            '    this.tickRegion(tickCount, tickStart, scheduledEnd);',
            '} finally {',
            '    dev.astramc.core.NativeHooks.endTick(astraTickStarted);',
            '}',
        ])
    result, count = CALL.subn(replacement, text)
    if count != 1:
        raise ValueError(f'Expected exactly one scheduler hook; found {count}. Review upstream manually.')
    return result

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('checkout', type=pathlib.Path)
    args = parser.parse_args()
    checkout = args.checkout.resolve()
    props = (checkout / 'gradle.properties').read_text()
    if not re.search(r'(?m)^mcVersion\s*=\s*26\.3\s*$', props):
        raise SystemExit('Expected Canvas Minecraft 26.3')
    paths = [p for p in (checkout / 'canvas-server').rglob('TickRegionScheduler.java') if not any(x in ('.git','.gradle','build') for x in p.relative_to(checkout).parts)]
    if not paths:
        paths = [p for p in checkout.rglob('TickRegionScheduler.java') if not any(x in ('.git','.gradle','build') for x in p.relative_to(checkout).parts)]
    if len(paths) != 1:
        raise SystemExit(f'Expected one materialized scheduler, found {len(paths)}: {paths}')
    path = paths[0]
    result = patch(path.read_text(encoding='utf-8'))
    source = pathlib.Path(__file__).resolve().parents[1] / 'src/main/java/dev/astramc/core'
    destination = checkout / 'canvas-server/src/main/java/dev/astramc/core'
    if destination.exists():
        raise SystemExit('Overlay sources already exist')
    shutil.copytree(source, destination)
    path.write_text(result, encoding='utf-8')
    print('Native metrics hook installed:', path.relative_to(checkout))

if __name__ == '__main__':
    main()
