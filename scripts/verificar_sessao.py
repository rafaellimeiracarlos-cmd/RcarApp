#!/usr/bin/env python3
"""Verificações estruturais da sessão persistente e do logout 3.5.8.

A compilação e o teste de tela precisam ser executados em Android Studio.
"""
from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
k=r/'app/src/main/java/com/example/rcarpremium'
files={p.name:p.read_text(encoding='utf-8') for p in k.glob('*.kt')}
for p in (r/'app/src/main').rglob('*.xml'):
    ET.parse(p)
assert 'MainActivityPerfilInterno' in (r/'app/src/main/AndroidManifest.xml').read_text()
assert 'SessaoRcar.sairDaConta(this)' in files['MainActivityHome.kt']
assert 'SessaoRcar.sairDaConta(this)' in files['MainActivityPerfilInterno.kt']
assert 'SessaoRcar.sairDaConta(this)' in files['MainActivityPainelInterno.kt']
assert 'fun sairDaConta(activity: Activity)' in files['SessaoRcar.kt']
assert 'Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK' in files['SessaoRcar.kt']
assert 'RcarLocalStore.logout(activity.applicationContext)' in files['SessaoRcar.kt']
assert 'RcarLocalStore.sessaoRevogada(this)' in files['MainActivitycomprasonline.kt']
assert 'acesso.text = "FAÇA LOGIN"' in files['MainActivitycomprasonline.kt']
assert 'AUTH_PREFS = "rcar_auth_guard"' in files['RcarLocalStore.kt']
assert 'if (guard.getBoolean(AUTH_REVOKED, false)) return null' in files['RcarLocalStore.kt']
assert 'CART_PREFIX' in files['RcarLocalStore.kt']
assert 'if (!SessaoRcar.cliente(this))' in files['MainActivityPagamento.kt']
print('OK — XML, sessão, revogação, login público, preservação do carrinho e navegação sem tela autenticada.')
