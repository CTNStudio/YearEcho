import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import time

HERE = Path(__file__).resolve().parent
MAIN = HERE.parents[3]
MOD = 'yearecho'
JAVA = Path('src/main/java/top/ctnstudio/yearecho')
GENERATED = Path('src/generated/resources')
VERSIONS = {'1.21.1': 'NeoForge', '1.20.1': 'Forge', '26.1.2': 'NeoForge'}
HIDDEN = getattr(subprocess, 'CREATE_NO_WINDOW', 0)


def project(version):
    root = MAIN if version == '1.21.1' else MAIN.parent / (MAIN.name.removesuffix('1.21.1_NeoForge') + version + '_' + VERSIONS[version])
    properties = (root / 'gradle.properties').read_text(encoding='utf8').splitlines()
    if 'minecraft_version=' + version not in properties or 'mod_id=' + MOD not in properties:
        raise ValueError('Unexpected project: ' + str(root))
    return root


def git(root, *args):
    return subprocess.check_output(['git', '-c', 'core.safecrlf=false', '-c', 'core.whitespace=cr-at-eol', *args],
                                   cwd=root, creationflags=HIDDEN).decode('utf8')


def status(root):
    rows = git(root, 'status', '--porcelain', '--branch').splitlines()
    print(root.name, rows[0], 'changed:', len(rows) - 1)
    print(*rows[1:11], sep='\n')
    git(root, 'diff', '--check', 'HEAD', '--', 'src', 'docs', '.agents', 'AGENTS.md')


def advancement(root, version, name, expected):
    folder = root / GENERATED
    directory = 'advancements' if version == '1.20.1' else 'advancement'
    path = folder / 'data' / MOD / directory / (name + '.json')
    entry = json.loads(path.read_text(encoding='utf8'))
    criteria = entry['criteria']
    groups = entry.get('requirements', [[key] for key in criteria])
    if not criteria or not all(groups) or set(sum(groups, [])) != set(criteria):
        raise ValueError('Missing or unknown criteria')
    if expected and (len(groups) != 1 or set(groups[0]) != set(expected)):
        raise ValueError('Expected a single OR group: ' + str(expected))
    triggers = (root / JAVA / 'registry/YearEchoCriteriaTriggers.java').read_text(encoding='utf8')
    for condition in criteria.values():
        key = condition['trigger']
        if key.startswith(MOD + ':') and '"' + key.split(':')[1] + '"' not in triggers:
            raise ValueError('Trigger missing from registry source: ' + key)
    display = entry['display']
    icon = display['icon']['item' if version == '1.20.1' else 'id']
    for lang in ('en_us', 'zh_cn'):
        messages = json.loads((folder / 'assets' / MOD / 'lang' / (lang + '.json')).read_text(encoding='utf8'))
        for field in ('title', 'description'):
            if not messages[display[field]['translate']].strip():
                raise ValueError('Empty translation: ' + field)
    print(version, name, messages[display['title']['translate']], icon, groups, 'static OK')


def read_recipe(root, version, name):
    folder = root / GENERATED / 'data' / MOD
    suffix = 's' if version == '1.20.1' else ''
    path = folder / ('recipe' + suffix) / (name + '.json')
    entry = json.loads(path.read_text(encoding='utf8'))

    def ingredient(value):
        if version != '26.1.2':
            if not isinstance(value, dict) or set(value) not in ({'item'}, {'tag'}):
                raise ValueError(f'Unsupported ingredient: {value}')
            if 'item' in value and str(value['item']).startswith('#'):
                raise ValueError(f'Invalid item: {value}')
            value = '#' + value['tag'] if 'tag' in value else value['item']
        if not isinstance(value, str) or not re.fullmatch('#?[a-z0-9_.-]+:[a-z0-9_./-]+', value):
            raise ValueError(f'Unsupported ingredient: {value}')
        return value

    kind = entry['type']
    if kind in ('minecraft:crafting_shaped', 'yearecho:fixed_orientation'):
        keys = {key: ingredient(value) for key, value in entry['key'].items()}
        pattern = entry['pattern']
        if not isinstance(pattern, list) or not keys or set(''.join(pattern)) - {' '} != keys.keys():
            raise ValueError('Inconsistent pattern and ingredient keys')
        if len({len(row) for row in pattern}) != 1:
            raise ValueError('Inconsistent row widths')
        inputs = [[keys[c] if c != ' ' else None for c in row] for row in pattern]
    elif kind == 'minecraft:crafting_shapeless':
        inputs = sorted(ingredient(value) for value in entry['ingredients'])
    else:
        raise ValueError(f'No static crafting comparison for {kind}')
    result = entry['result']
    item = result['item' if suffix else 'id']
    count = result.get('count', 1)
    if not inputs or not isinstance(item, str) or not item or type(count) is not int or count < 1:
        raise ValueError('Missing inputs or invalid result')

    # Recipe unlocks have no display or translation fields.
    unlocks = list((folder / ('advancement' + suffix) / 'recipes').glob('*/' + name + '.json'))
    if len(unlocks) != 1:
        raise ValueError(f'Expected one unlock advancement, found {len(unlocks)}')
    unlock = json.loads(unlocks[0].read_text(encoding='utf8'))
    criterion = unlock['criteria']['has_the_recipe']
    target = MOD + ':' + name
    if (criterion['trigger'] != 'minecraft:recipe_unlocked' or criterion['conditions']['recipe'] != target
            or unlock['rewards']['recipes'] != [target]):
        raise ValueError(f'Wrong recipe reference in {unlocks[0]}')
    return {'type': kind, 'inputs': inputs, 'item': item, 'count': count}


def compare_recipes(roots, names):
    print('Generated JSON only: inputs, type, result and unlock references. No DataGen, matching or network tests.')
    first = next(iter(roots))
    for name in dict.fromkeys(names):
        for version, root in roots.items():
            try:
                current = read_recipe(root, version, name)
            except (KeyError, TypeError, AttributeError, ValueError, OSError) as error:
                raise ValueError(f'{version} {name}: {error}') from error
            if version == first:
                reference = current
            elif current != reference:
                raise ValueError(f'{name} differs: {first} {reference} != {version} {current}')
        print(', '.join(roots), name, json.dumps(reference), 'unlock references OK')


def java_home(version):
    major = '25' if version == '26.1.2' else '21'
    override = os.environ.get('YEARECHO_JAVA_' + major)
    homes = [Path(override)] if override else []
    if not override:
        if os.environ.get('JAVA_HOME'):
            homes.append(Path(os.environ['JAVA_HOME']))
        if shutil.which('java'):
            homes.append(Path(shutil.which('java')).resolve().parents[1])
        homes.extend(sorted((Path.home() / '.jdks').glob('*-' + major + '*'), key=lambda path: not path.name.startswith('openjdk-')))
    for home in homes:
        release = home / 'release'
        if release.is_file() and (home / 'bin' / ('javac.exe' if os.name == 'nt' else 'javac')).is_file():
            if re.search(r'^JAVA_VERSION="' + major + r'[."]', release.read_text(encoding='utf8'), re.M):
                return home
    raise ValueError('Set YEARECHO_JAVA_' + major + ' to a compatible JDK home')


def test_result(details, case):
    passed = re.search(r'All ([1-9][0-9]*) required tests? passed', details)
    if not passed or 'YearEcho isolated:' not in details:
        return None
    if case:
        name = MOD + ':' + case
        selectors = ('Will run tests matching ' + name + ' (1 tests)',
                     'Each test that matches ' + name + ' will be run 1 times (total: 1)')
        if passed[1] != '1' or not any(message in details for message in selectors):
            return None
    return passed[0]


def build(root, version, options, label):
    home = java_home(version)
    tasks = {'compile': ['compileJava'], 'check': ['check'], 'test': ['runGameTestServer'],
             'data': ['runData', 'preparePortResources'] if version == '1.21.1' else ['generateData']}
    args = [str(root / ('gradlew.bat' if os.name == 'nt' else 'gradlew')), '--max-workers=2',
            '--console=plain', '--no-configuration-cache', '-I', str(HERE / 'yearecho.gradle'), '-PyearechoRun=' + label]
    if not options.online:
        args.append('--offline')
    if options.case:
        args.append('-PyearechoCase=' + MOD + ':' + options.case)
    args.extend(tasks[options.mode])
    log = root / 'build' / 'yearecho-flow' / (label + '.log')
    print(version, home.name, ' '.join(args[7:]), log, flush=True)
    if options.dry_run:
        if options.mode == 'data' and version == '1.21.1':
            print(version, 'runData (DataGen --all, including languages) -> src/generated/resources/, '
                           'preparePortResources -> build/port-resources/')
        elif options.mode == 'data':
            print(version, 'runData (client) + runServerData (server) -> generateData -> src/generated/resources/')
        elif options.mode == 'check':
            extra = ' with renameJar' if version == '1.20.1' else ''
            print(version, 'check includes verifySimulation' + extra + ', no GameTest or recipe matching')
        return True
    started = time.monotonic()
    log.parent.mkdir(exist_ok=True, parents=True)
    with log.open('xb') as stream:
        result = subprocess.run(args, cwd=root, env=dict(os.environ, JAVA_HOME=str(home)),
                                stdout=stream, stderr=subprocess.STDOUT, creationflags=HIDDEN)
    details = log.read_text(encoding='utf8', errors='replace')
    passed = test_result(details, options.case) if options.mode == 'test' else ''
    success = result.returncode == 0 and 'BUILD SUCCESSFUL' in details
    if options.mode == 'test':
        success = success and bool(passed)
    summary = passed if success else ' | '.join(
        line[:220] for line in details.splitlines() if re.search(r'错误:|error:|AssertionError|^> |failed!|no tests|^Caused by:', line)
        and not line.startswith('> Task '))[:520]
    if not success and not summary:
        summary = 'Missing or inconsistent result; inspect ' + str(log)
    print(version, 'OK' if success else 'FAILED', '%.1fs' % (time.monotonic() - started), summary, flush=True)
    return success


def main():
    parser = argparse.ArgumentParser(
        description='Java worktrees. Default: read-only status.',
        epilog='recipe reads selected generated JSON only. data writes generated resources, including languages. '
               'check includes verifySimulation. test starts a GameTest server separately.')
    parser.add_argument('mode', nargs='?', default='status',
                        choices=['status', 'advancement', 'recipe', 'compile', 'data', 'test', 'check'])
    parser.add_argument('--versions', nargs='+', choices=VERSIONS)
    parser.add_argument('--id', action='append', help='One advancement or recipe ID without namespace. Repeat for recipes.')
    parser.add_argument('--any-of', nargs='+')
    parser.add_argument('--case', help='Exact test ID without namespace, 26.1.2 only')
    parser.add_argument('--dry-run', action='store_true', help='Preview Gradle commands without resolving their task graph')
    parser.add_argument('--online', action='store_true', help='Allow Gradle dependency resolution')
    options = parser.parse_args()
    if options.case and (options.mode != 'test' or not re.fullmatch('[a-z0-9_]+', options.case)):
        parser.error('--case requires test and a simple test ID')
    if options.mode in ('advancement', 'recipe'):
        if not options.id or not all(re.fullmatch('[a-z0-9_-]+(?:/[a-z0-9_-]+)*', name) for name in options.id):
            parser.error(options.mode + ' requires --id with exact resource paths')
        if options.mode == 'advancement' and len(options.id) != 1:
            parser.error('advancement requires one ID')
        if options.mode == 'recipe' and not options.versions:
            parser.error('recipe requires explicit --versions')
    elif options.id:
        parser.error('--id requires advancement or recipe')
    if options.any_of and options.mode != 'advancement':
        parser.error('--any-of requires advancement')
    defaults = ['1.21.1', '26.1.2'] if options.mode == 'data' else list(VERSIONS)
    versions = list(dict.fromkeys(options.versions or (['26.1.2'] if options.case else defaults)))
    if options.case and versions != ['26.1.2']:
        parser.error('Named test selection requires 26.1.2; refusing to widen scope')
    if options.mode in ('test', 'check') and not (options.versions or options.case):
        parser.error('Select --versions explicitly for broader verification')
    if options.mode == 'data' and '1.20.1' in versions:
        parser.error('Forge uses 1.21.1 preparePortResources, then ports.py resource')
    roots = {version: project(version) for version in versions}
    started = time.monotonic()
    if options.mode == 'recipe':
        compare_recipes(roots, options.id)
    elif options.mode in ('status', 'advancement'):
        for version, root in roots.items():
            if options.mode == 'status':
                status(root)
            else:
                advancement(root, version, options.id[0], options.any_of)
    else:
        label = datetime.now().strftime('%Y%m%d-%H%M%S-%f') + '-' + options.mode
        with ThreadPoolExecutor(max_workers=3) as pool:
            jobs = [pool.submit(build, root, version, options, label) for version, root in roots.items()]
            results = [job.result() for job in jobs]
        if not all(results):
            return 1
    print('Wall time: %.2fs' % (time.monotonic() - started))
    return 0


if __name__ == '__main__':
    try:
        raise SystemExit(main())
    except (ValueError, OSError, KeyError, subprocess.CalledProcessError) as failure:
        raise SystemExit(str(failure))
