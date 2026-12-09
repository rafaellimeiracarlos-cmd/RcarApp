"""Validações estruturais e de controles de pré-publicação, sem depender de SDK Android."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
files = list((root / "app/src/main/res").rglob("*.xml"))
files.append(root / "app/src/main/AndroidManifest.xml")
failed = []
for f in files:
    try:
        ET.parse(f)
    except Exception as err:
        failed.append(f"XML inválido: {f.relative_to(root)}: {err}")

gradle = (root / "app/build.gradle.kts").read_text()
manifest = (root / "app/src/main/AndroidManifest.xml").read_text()
repository = (root / "app/src/main/java/com/example/rcarpremium/UsuarioLocalRepository.kt").read_text()
checks = {
    "targetSdk 36": bool(re.search(r"targetSdk\s*=\s*36", gradle)),
    "release local auth desativada": 'buildConfigField("boolean", "ALLOW_LOCAL_ACCOUNTS", "false")' in gradle,
    "release bloqueado até backend real": "INTEGRAÇÃO PENDENTE" in gradle,
    "sem constantes de senhas predefinidas": all(s not in repository for s in ("CEO_PASSWORD", "FUNCIONARIO_PASSWORD", "cadastrarAdminInicial", "cadastrarFuncionarioInicial")),
    "sem auto-elevação DEV": "garantirPapelDevDoRafael" not in repository,
    "backup desativado": 'android:allowBackup="false"' in manifest,
    "HTTPS exigido": 'android:usesCleartextTraffic="false"' in manifest,
    "exclusão no app": '.MainActivityExcluirConta' in manifest,
    "endpoint exclusão servidor": '@APP.delete("/v1/auth/me"' in (root / 'backend/app.py').read_text(),
    "páginas públicas preparadas": (root / "backend/public/privacy.html").exists() and (root / "backend/public/account-deletion.html").exists(),
}
for label, ok in checks.items():
    print(f"{'OK' if ok else 'FALHA'} - {label}")
    if not ok:
        failed.append(label)
print(f"XML: {len(files)} arquivos verificados")
if failed:
    for issue in failed:
        print('ERRO:', issue)
    sys.exit(1)
print('AUDITORIA ESTRUTURAL APROVADA; publicação permanece bloqueada por itens externos e integração de backend.')
