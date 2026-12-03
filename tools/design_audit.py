#!/usr/bin/env python3
"""Compose port of the mobile-app-design checks: contrast, touch targets, accessibility.
Usage: python3 -I audit.py <app/src/main/java/...> [--json out.json]"""
import json, os, re, sys

# ---------- 1. Contrast (WCAG formula, same as check-contrast.py) ----------
def lum(h):
    h = h.lstrip('#')[-6:]
    c = [int(h[i:i+2], 16) / 255 for i in (0, 2, 4)]
    c = [x / 12.92 if x <= 0.03928 else ((x + .055) / 1.055) ** 2.4 for x in c]
    return .2126 * c[0] + .7152 * c[1] + .0722 * c[2]
def ratio(a, b):
    l1, l2 = sorted([lum(a), lum(b)], reverse=True)
    return (l1 + .05) / (l2 + .05)

def theme_pairs(root):
    col = open(os.path.join(root, 'ui/theme/Color.kt')).read()
    thm = open(os.path.join(root, 'ui/theme/Theme.kt')).read()
    pairs = []
    def get(src, name):
        m = re.search(name + r'\s*=\s*Color\(0x([0-9A-Fa-f]{8})\)', src)
        return m.group(1)[2:] if m else None
    light = {k: get(thm.split('val card = Color(0xFFFFFFFF)')[1], k) for k in ('onSurface', 'onSurfaceVariant', 'background')}
    dark = {k: get(thm.split('val card = Color(0xFF1C1C1E)')[1], k) for k in ('onSurfaceVariant', 'background')}
    pairs += [('light: body text on card', light['onSurface'], 'FFFFFF', 4.5),
              ('light: secondary text on card', light['onSurfaceVariant'], 'FFFFFF', 4.5),
              ('light: secondary text on background', light['onSurfaceVariant'], light['background'], 4.5),
              ('dark: secondary text on card', dark['onSurfaceVariant'], '1C1C1E', 4.5),
              ('dark: secondary text on background', dark['onSurfaceVariant'], '000000', 4.5)]
    named = dict(re.findall(r'val (\w+) = Color\(0x[0-9A-Fa-f]{2}([0-9A-Fa-f]{6})\)', col))
    for block in re.finditer(r'ThemePreset\.(\w+) -> (light|dark)ColorScheme\(\s*primary = (?:Color\(0x[0-9A-Fa-f]{2}([0-9A-Fa-f]{6})\)|(\w+))', col):
        name, mode, hx, ref = block.groups()
        hx = hx or named.get(ref)
        if not hx: continue
        bgs = [('card', 'FFFFFF'), ('background', 'F2F2F7')] if mode == 'light' else [('card', '1C1C1E'), ('background', '000000')]
        for bn, bg in bgs:
            pairs.append((f'{mode} {name}: accent text on {bn}', hx, bg, 4.5))
    m = re.search(r'else -> darkColorScheme\(\s*primary = (\w+)', col)
    if m and m.group(1) in named:
        pairs.append(('dark default: accent on card', named[m.group(1)], '1C1C1E', 4.5))
    # inline colour literals used as text in screens
    return pairs

def contrast(root):
    out = []
    cyc = open(os.path.join(root, 'ui/screens/CycleScreen.kt')).read()
    hc = dict(re.findall(r'val (period\w*) = Color\(0x[0-9A-Fa-f]{2}([0-9A-Fa-f]{6})\)', cyc))
    extra = [('Cycle: white on period/today', 'FFFFFF', hc.get('period', 'FFFFFF'), 4.5),
             ('Cycle: period day number', hc.get('periodInk', '000000'), hc.get('periodSoft', 'FFFFFF'), 4.5)]
    for label, fg, bg, need in theme_pairs(root) + extra:
        r = ratio(fg, bg)
        if r < need: out.append(('Theme', f'{label}: #{fg} on #{bg} = {r:.2f}:1 (needs {need}:1)'))
    return out

# ---------- 2 & 3. Static Compose scans ----------
EMOJI = re.compile('[\U0001F300-\U0001FAFF☀-✒✔-➿]')  # check mark allowed
def scan(root):
    touch, a11y, grid = [], [], []
    for dp, _, fs in os.walk(os.path.join(root, 'ui')):
        for f in fs:
            if not f.endswith('.kt') or 'theme' in dp: continue
            p = os.path.join(dp, f); scr = f.replace('.kt', '')
            lines = open(p, encoding='utf-8').read().split('\n')
            for i, l in enumerate(lines, 1):
                ctx = ' '.join(lines[i-1:i+2])
                # Touch: a clickable whose explicit size is under 48dp
                m = re.search(r'\.size\((\d+)\.dp\)', l)
                if m and int(m.group(1)) < 48 and re.search(r'\.clickable|\.toggleable|\.selectable', l) and 'minimumInteractiveComponentSize' not in l:
                    touch.append((scr, f'line {i}: {m.group(1)}dp tap area (needs 48dp)'))
                m = re.search(r'(IconButton|Checkbox|RadioButton|Switch)\([^)]*Modifier\.size\((\d+)\.dp\)', ctx)
                if m and int(m.group(2)) < 48:
                    touch.append((scr, f'line {i}: {m.group(1)} shrunk to {m.group(2)}dp'))
                m = re.search(r'\.height\((\d+)\.dp\)\.clickable|\.clickable[^\n]*\.padding\(vertical = ([0-5])\.dp\)', l)
                if m:
                    touch.append((scr, f'line {i}: short tap row (height {m.group(1) or "pad " + m.group(2)})'))
                # A11y
                if re.search(r'Icon\([^)]*contentDescription = null', l) and re.search(r'IconButton|clickable', ' '.join(lines[max(0,i-3):i])) and not re.search(r'\bText\(', ' '.join(lines[i:i+3])):  # icon beside a text label is decorative
                    a11y.append((scr, f'line {i}: tappable icon has no label'))
                if re.search(r'(Text|Icon)\(\s*"[^"]*' + EMOJI.pattern, l) or re.search(r'Text\([^)]*\bif\b[^)]*"' + EMOJI.pattern, l):
                    a11y.append((scr, f'line {i}: emoji used as UI icon/label'))
                m = re.search(r'fontSize = (\d+)\.sp', l)
                if m and int(m.group(1)) < 11:
                    a11y.append((scr, f'line {i}: {m.group(1)}sp text is too small'))
                if re.search(r'Image\([^)]*contentDescription = null', ctx) and 'decorative' not in ctx:
                    a11y.append((scr, f'line {i}: image has no description'))
                if re.search(r'Color\(0x[0-9A-Fa-f]{8}\)', l) and re.search(r'color =|tint =', l) and f not in ('InteractiveMapAndCallOverlay.kt', 'LiveWidgetStudioSheet.kt'):
                    a11y.append((scr, f'line {i}: hard-coded colour ignores theme/dark mode'))
                if re.search(r'"[^"]*\w[^"]*\u2014|\u2014[^"]*\w[^"]*"', l):  # lone placeholder and en-dash ranges are fine
                    a11y.append((scr, f'line {i}: dash in visible copy'))
                # HIG Doctor: clickable without a semantic role
                if re.search(r'\.clickable\s*(\{|\((?![^)]*role\s*=))', l):
                    a11y.append((scr, f'line {i}: tappable area has no role for screen readers'))
                # ceorkm: 8-point grid (4pt half-step allowed; 1-2dp hairlines exempt)
                for sm in re.finditer(r'(?:\.padding\(|spacedBy\(|PaddingValues\(|Spacer\(Modifier\.(?:height|width)\()[^()]*\)', l):
                    for v in re.findall(r'\b(\d+)\.dp', sm.group(0)):
                        if int(v) > 2 and int(v) % 4:
                            grid.append((scr, f'line {i}: {v}dp spacing is off the 8pt grid'))
    return touch, a11y, grid

def main():
    root = sys.argv[1]
    c = contrast(root); t, a, g = scan(root)
    res = {'contrast': c, 'touch': t, 'a11y': a, 'grid': g}
    for k, v in res.items():
        print(f'\n## {k}: {len(v)} issue(s)')
        by = {}
        for s, msg in v: by.setdefault(s, []).append(msg)
        for s, msgs in sorted(by.items()):
            print(f'  {s} ({len(msgs)})')
            for m in msgs[:60]: print('    -', m)
    if '--json' in sys.argv:
        json.dump({k: len(v) for k, v in res.items()}, open(sys.argv[sys.argv.index('--json') + 1], 'w'))

main()
