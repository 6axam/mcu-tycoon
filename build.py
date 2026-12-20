"""Build the offline HTML and source archive with the Python standard library."""
from pathlib import Path
from base64 import b64encode
from zipfile import ZipFile, ZIP_DEFLATED
import re
root = Path(__file__).resolve().parent
def uri(file, mime):
    return 'data:' + mime + ';base64,' + b64encode((root / file).read_bytes()).decode()
def script(match):
    return '<script>\n' + (root / match[1]).read_text() + '\n</script>'
html = (root / 'index.html').read_text()
style = (root / 'game.css').read_text()
for file, mime in [('garage.png','image/png'), ('office.png','image/png'), ('russo.ttf','font/ttf')]:
    style = style.replace('url('+file+')', 'url('+uri(file,mime)+')')
html = html.replace('href="icon.svg"', 'href="'+uri('icon.svg','image/svg+xml')+'"')
html = html.replace('<link rel="stylesheet" href="game.css">', '<style>'+style+'</style>')
html = re.sub(r'<script src="([^"]+)"></script>', script, html)
html = html.replace('</body>', '<!-- Russo One\n'+(root/'OFL.txt').read_text()+'\n-->\n</body>')
(root / 'MCU-Tycoon.html').write_text(html)
with ZipFile(root / 'MCU-Tycoon.zip', 'w', compression=ZIP_DEFLATED, compresslevel=9) as z:
    for name in ['index.html','game.css','garage.png','office.png','icon.svg','russo.ttf','OFL.txt','build.py','README.md','tests/economy.cjs','tests/browser.cjs','MCU-Tycoon.html']:
        z.write(root / name, name)
    for file in sorted(root.glob('*.js')):
        z.write(file,file.name)

    for file in sorted((root / 'android').rglob('*')):
        if file.is_file():
            z.write(file, file.relative_to(root))
    if (root / 'MCU-Tycoon.apk').exists():
        z.write(root / 'MCU-Tycoon.apk', 'MCU-Tycoon.apk')
