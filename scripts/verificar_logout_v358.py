#!/usr/bin/env python3
"""Auditoria estrutural do fluxo de logout. Não substitui teste no emulador."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

base=Path(__file__).resolve().parents[1]
src=base/'app/src/main/java/com/example/rcarpremium'
app=base/'app/src/main'
local=(src/'RcarLocalStore.kt').read_text(encoding='utf-8')
session=(src/'SessaoRcar.kt').read_text(encoding='utf-8')
home=(src/'MainActivitycomprasonline.kt').read_text(encoding='utf-8')
gradle=(base/'app/build.gradle.kts').read_text(encoding='utf-8')
assert 'AUTH_PREFS = "rcar_auth_guard"' in local
assert 'getBoolean(AUTH_REVOKED, false)' in local
assert 'guard.getBoolean(AUTH_INITIALIZED, false)' in local
assert 'fun logout(context: Context)' in local
assert 'return (guardSaved || legacySaved) && currentEmail(context) == null' in local
assert 'fun sairDaConta(activity: Activity)' in session
assert 'RcarLocalStore.logout(activity.applicationContext)' in session
assert 'abrirLojaPublica(activity, saidaConfirmada = true)' in session
assert 'Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK' in session
assert 'acesso.text = "FAÇA LOGIN"' in home
assert 'cadastro.text = "CADASTRO"' in home
assert 'RcarLocalStore.sessaoRevogada(this)' in home
assert '"3.5.8"' in gradle
assert 'versionCode = 24' in gradle
for file in ['MainActivityHome.kt','MainActivityPerfilInterno.kt','MainActivityPainelInterno.kt']:
    assert 'SessaoRcar.sairDaConta(this)' in (src/file).read_text()
for f in app.rglob('*.xml'):
    ET.parse(f)
for file in ['backup_rules.xml','data_extraction_rules.xml']:
    body=(app/'res/xml'/file).read_text()
    assert 'rcarpremium_app.xml' in body and 'rcar_auth_guard.xml' in body
assert (base/'app/src/androidTest/java/com/example/rcarpremium/LogoutRealInstrumentedTest.kt').is_file()
print('OK: logout centralizado, autenticação revogável, botões públicos, versões, backups e arquivos XML válidos')
