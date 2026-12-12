"""Package source, retaining frontend/src/shared/data and excluding backend runtime DBs."""
from pathlib import Path
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
EXCLUDED_DIRS = {'node_modules', 'dist', 'target', '.git', '__pycache__'}

def included(path):
    relative = path.relative_to(ROOT)
    return (path.is_file()
            and not EXCLUDED_DIRS.intersection(relative.parts)
            and relative.parts[:2] != ('backend', 'data')
            and path.name not in {'.DS_Store', '.env'} and not path.name.startswith('.attach_pid') and 'backups' not in relative.parts
            and path.suffix != '.zip')

def main():
    output = Path(sys.argv[1]).resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    files = sorted(p for p in ROOT.rglob('*') if included(p))
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as archive:
        for path in files:
            archive.write(path, Path('airline-project') / path.relative_to(ROOT))
    with zipfile.ZipFile(output) as archive:
        names = set(archive.namelist())
        for tree in ['frontend/src', 'backend/src']:
            for source in (ROOT / tree).rglob('*'):
                if source.is_file():
                    assert (Path('airline-project') / source.relative_to(ROOT)).as_posix() in names, source
        assert 'airline-project/frontend/src/shared/data/holidays.js' in names
        assert archive.testzip() is None
    print(f'{output}: {len(files)} files, {output.stat().st_size} bytes; all frontend/backend source included')

if __name__ == '__main__':
    main()
