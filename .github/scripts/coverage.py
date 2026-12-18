"""Collect Android debug coverage and combine compatible JaCoCo execution data."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import urllib.request
import xml.etree.ElementTree as ET

PACKAGE = 'com/aoooa/adb/'
USB = PACKAGE + 'bridge/UsbChannel'
SHA = '8f748683833d4dc4d72cea5d6b43f49344687b831e0582c97bcb9b984e3de0a3'
JAR = 'org.jacoco.cli-0.8.13-nodeps.jar'
# Maven Central 官方 repository-metadata.xml 列出的 Google Cloud 镜像优先，最后回退到主站。
URLS = [
    'https://maven-central.storage-download.googleapis.com/maven2/org/jacoco/org.jacoco.cli/0.8.13/' + JAR,
    'https://maven-central-eu.storage-download.googleapis.com/maven2/org/jacoco/org.jacoco.cli/0.8.13/' + JAR,
    'https://maven-central-asia.storage-download.googleapis.com/maven2/org/jacoco/org.jacoco.cli/0.8.13/' + JAR,
    'https://repo1.maven.org/maven2/org/jacoco/org.jacoco.cli/0.8.13/' + JAR,
]
CACHE = Path(os.environ.get('JACOCO_CLI_CACHE', str(Path.home() / '.cache' / 'jacoco-cli')))


def require(ok, message):
    if not ok:
        raise SystemExit(message)


def fetch_cli():
    cached = CACHE / JAR
    if cached.is_file() and hashlib.sha256(cached.read_bytes()).hexdigest() == SHA:
        return cached
    errors = []
    for url in URLS:
        try:
            with urllib.request.urlopen(url, timeout=30) as response:
                jar = response.read()
        except Exception as error:
            errors.append(f'{url}: {error}')
            continue
        if hashlib.sha256(jar).hexdigest() != SHA:
            errors.append(f'{url}: checksum mismatch')
            continue
        CACHE.mkdir(parents=True, exist_ok=True)
        temp = cached.with_suffix('.tmp')
        temp.write_bytes(jar)
        temp.replace(cached)
        return cached
    raise SystemExit('Could not download JaCoCo CLI: ' + '; '.join(errors))


def collect(kind):
    build = Path('app/build')
    suffix = '.exec' if kind == 'jvm' else '.ec'
    raw = [p for p in build.rglob('*' + suffix) if p.is_file() and p.stat().st_size and 'debug' in str(p).lower()]
    require(raw, f'Missing {kind} debug {suffix} data')
    out = Path('raw-coverage-' + kind)
    out.mkdir()
    (out / 'commit.txt').write_text(os.environ['GITHUB_SHA'])
    for index, path in enumerate(sorted(raw)):
        shutil.copyfile(path, out / f'{index}{suffix}')
    roots = [build / 'tmp/kotlin-classes/debug']
    roots.extend(build.glob('intermediates/javac/debug/**/classes'))
    for root in roots:
        for path in (root / PACKAGE).rglob('*.class'):
            if path.name in ('R.class', 'BuildConfig.class') or path.name.startswith('R$'):
                continue
            dest = out / 'classes' / path.relative_to(root)
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, dest)
    require((out / 'classes' / (USB + '.class')).is_file(), 'Missing original UsbChannel class')
    shutil.copytree('app/src/main/java', out / 'src')


def number(stream, size):
    data = stream.read(size)
    require(len(data) == size, 'Truncated JaCoCo file')
    return int.from_bytes(data, 'big')


def utf(stream):
    length = number(stream, 2)
    data = stream.read(length)
    require(len(data) == length, 'Truncated JaCoCo name')
    return data.decode('utf-8', errors='replace')


def usb_class(name):
    return name == USB or name.startswith(USB + '$')


def filter_data(path, target, classes, usb_only=False):
    # Preserve the JaCoCo header, session metadata and exact probe bitmaps.
    source = path.read_bytes()
    import io
    stream = io.BytesIO(source)
    kept = set()
    with target.open('xb') as output:
        while stream.tell() < len(source):
            start = stream.tell()
            kind = number(stream, 1)
            keep = True
            if kind == 1:
                require(number(stream, 4) == 0xc0c01007, 'Unsupported JaCoCo format')
            elif kind == 16:
                utf(stream)
                number(stream, 16)
            elif kind == 17:
                class_id = number(stream, 8)
                name = utf(stream)
                count = 0
                for shift in range(0, 35, 7):
                    byte = number(stream, 1)
                    count |= (byte & 127) << shift
                    if byte < 128:
                        break
                else:
                    raise SystemExit('Invalid probe count')
                stream.seek((count + 7) // 8, 1)
                require(stream.tell() <= len(source), 'Truncated probes')
                keep = usb_class(name) if usb_only else name in classes
                if keep:
                    require(classes.get(name) == class_id, f'Bytecode mismatch: {name} in {path}')
                    kept.add(name)
            else:
                raise SystemExit(f'Unexpected block {kind} in {path}')
            if keep:
                output.write(source[start:stream.tell()])
    return kept


def class_ids(root):
    # JaCoCo CRC64, reflected ISO polynomial. Android target bytecode is Java 17.
    table = []
    for n in range(256):
        for _ in range(8):
            n = (n >> 1) ^ (0xd800000000000000 if n & 1 else 0)
        table.append(n)
    for path in root.rglob('*.class'):
        crc = 0
        for byte in path.read_bytes():
            crc = (crc >> 8) ^ table[(crc ^ byte) & 255]
        yield path.relative_to(root).as_posix()[:-6], crc


def report(inputs, dest, usb):
    jvm, emulator = [inputs / ('raw-coverage-' + k) for k in ('jvm', 'emulator')]
    revision = (jvm / 'commit.txt').read_text().strip()
    require(revision and revision == (emulator / 'commit.txt').read_text().strip(), 'Different cloud commits')
    if os.getenv('GITHUB_SHA'):
        require(revision == os.environ['GITHUB_SHA'], 'Wrong workflow revision')
    ids = dict(class_ids(jvm / 'classes'))
    require(USB in ids and ids == dict(class_ids(emulator / 'classes')), 'Cloud class sets or IDs differ')
    with tempfile.TemporaryDirectory() as folder:
        tmp = Path(folder)
        data = []
        for root, suffix in [(jvm, '*.exec'), (emulator, '*.ec')]:
            matched = set()
            for raw in sorted(root.glob(suffix)):
                out = tmp / f'{len(data)}.exec'
                matched.update(filter_data(raw, out, ids))
                data.append(out)
            require(matched, f'No matching app classes: {root}')
        if usb:
            out = tmp / 'usb.exec'
            require(USB in filter_data(usb, out, ids, True), 'No matching UsbChannel data')
            data.append(out)
        cli = fetch_cli()
        dest.mkdir(parents=True, exist_ok=False)
        cmd = ['java', '-jar', cli]
        merged = dest / 'combined.exec'
        subprocess.run(cmd + ['merge', *data, '--destfile', merged], check=True)
        subprocess.run(cmd + ['report', merged, '--classfiles', jvm / 'classes', '--sourcefiles', jvm / 'src', '--html', dest / 'html', '--xml', dest / 'coverage.xml', '--encoding', 'UTF-8'], check=True)
    xml = ET.parse(dest / 'coverage.xml')
    sources = 'JVM + Emulator' + (' + USB (UsbChannel only)' if usb else '')
    lines = ['## ' + sources, '', 'Commit: ' + revision, '', '|Metric|Covered|Total|Coverage|', '|---|---:|---:|---:|']
    for metric in xml.findall('./counter'):
        hit = int(metric.get('covered'))
        total = hit + int(metric.get('missed'))
        rate = f'{hit / total:.2%}' if total else 'N/A'
        lines.append(f'|{metric.get("type")}|{hit}|{total}|{rate}|')
    (dest / 'summary.md').write_text('\n'.join(lines) + '\n')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest='mode', required=True)
    sub.add_parser('collect').add_argument('kind', choices=['jvm', 'emulator'])
    rep = sub.add_parser('report')
    rep.add_argument('inputs', type=Path)
    rep.add_argument('dest', type=Path)
    rep.add_argument('--usb', type=Path)
    args = parser.parse_args()
    if args.mode == 'collect':
        collect(args.kind)
    else:
        report(args.inputs, args.dest, args.usb)
