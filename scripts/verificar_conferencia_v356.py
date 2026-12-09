#!/usr/bin/env python3
"""Verificações estáticas do novo fluxo com/sem nota; não substitui build Android."""
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1] / 'app' / 'src' / 'main'
SOURCES = ROOT / 'java' / 'com' / 'example' / 'rcarpremium'

for resource in ROOT.rglob('*.xml'):
    ET.parse(resource)

stock = (SOURCES / 'MainActivityEstoque.kt').read_text()
conf = (SOURCES / 'MainActivityConferenciaEstoque.kt').read_text()
store = (SOURCES / 'EstoqueConferenciaStore.kt').read_text()
manifest = (ROOT / 'AndroidManifest.xml').read_text()

assert 'abrirOpcoesConferencia(product)' in stock
assert 'abrirConferencia("NOTA", produto)' in stock
assert 'abrirConferencia("SEM_NOTA", produto)' in stock
assert 'MainActivityConferenciaEstoque' in manifest
assert 'manualForm(suggestedProduct)' in conf
assert 'val barcodeInput' in conf and 'REGISTRAR CÓDIGO DIGITADO' in conf
assert 'iniciarConferenciaSemNota' in conf
assert 'iniciarConferenciaSemNota' in store and 'actor, EM_CONFERENCIA' in store
assert 'finalizarContagem' in store and 'requireCeo' in store
assert 'saveConferenceApprovalAtomically' in store
assert 'if (ref.startsWith("REPO:"))' in store

print('OK: XML válido, opções com/sem nota, scanner/digitação, fluxo pendente e aprovação CEO conectados.')
