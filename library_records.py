"""Prelink the Java numeric guest library."""
from pathlib import Path

NUMERIC = Path(__file__).resolve().with_name('numeric.c')
GROUPS = {
    'numeric': ({'numeric.ts': f'import {{ java_i32 }} from "{NUMERIC}"; java_i32(1.2);'},
                {'jvm-numeric': NUMERIC}),
}
