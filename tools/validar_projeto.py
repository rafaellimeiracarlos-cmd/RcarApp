#!/usr/bin/env python3
"""Auditoria estrutural: não substitui compilação Android/execução em emulador."""
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path

root = Path(__file__).resolve().parents[1]
src = root/'app/src/main'
kt = sorted((src/'java').rglob('*.kt'))
xml = sorted((src/'res').rglob('*.xml'))
errors = []
for path in xml + [src/'AndroidManifest.xml']:
    try: ET.parse(path)
    except ET.ParseError as exc: errors.append(f'XML inválido: {path}: {exc}')
res_names={}
for folder in (src/'res').iterdir():
    if folder.is_dir():
        category=folder.name.split('-')[0]
        res_names.setdefault(category,set()).update(path.stem for path in folder.iterdir() if path.is_file())
all_ids=set()
for path in xml:
    all_ids.update(re.findall(r'@\+id/([A-Za-z_][\w]*)',path.read_text(errors='replace')))

for path in kt:
    text=path.read_text(errors='replace')
    for kind,name in re.findall(r'(?<!android\.)\bR\.(id|layout|drawable|xml|mipmap|menu)\.([A-Za-z_]\w*)',text):
        if kind=='id':
            if name not in all_ids: errors.append(f'R.id.{name} não declarado ({path.name})')
        elif name not in res_names.get(kind,set()):
            errors.append(f'R.{kind}.{name} não encontrado ({path.name})')

manifest=ET.parse(src/'AndroidManifest.xml')
android='{http://schemas.android.com/apk/res/android}'
activities={item.get(android+'name','').lstrip('.').split('.')[-1] for item in manifest.findall('.//activity')}
for path in kt:
    text=path.read_text(errors='replace')
    for klass in re.findall(r'Intent\s*\(\s*[^,\n]+,\s*(MainActivity\w+)::class\.java\s*\)',text):
        if klass not in activities: errors.append(f'{klass} não declarada no Manifest ({path.name})')

exported=[item.get(android+'name','') for item in manifest.findall('.//activity') if item.get(android+'exported')=='true']
if exported != ['.MainActivitycomprasonline']:
    errors.append(f'Atividades exportadas inesperadas: {exported}')

# Asserções das regras de negócio modificadas.
admin=(src/'java/com/example/rcarpremium/AdminLocalStore.kt').read_text()
ui=(src/'java/com/example/rcarpremium/MainActivityProdutosCadastrados.kt').read_text()
employee=(src/'java/com/example/rcarpremium/MainActivityProdutosFuncionario.kt').read_text()
product_form=(src/'java/com/example/rcarpremium/MainActivityCadastroProduto.kt').read_text()
checks={
    'Atribuição verifica sessão CEO/DEV': 'fun definirResponsavel' in admin and 'val actor = SessaoRcar.atual(context) ?: return false' in admin and 'repo.isCeo(actor.email)' in admin,
    'Atribuição preserva autoria': 'copy(responsavelEmail = responsavel)' in admin and 'copy(cadastradoPor = responsavel)' not in admin,
    'Campo responsável serializado': 'put("responsavelEmail", product.responsavelEmail' in admin and 'optString("responsavelEmail", "")' in admin,
    'Cadastro preserva responsável na edição': 'responsavelEmail = produtoOriginal?.responsavelEmail.orEmpty()' in product_form,
    'Funcionário vê produtos atribuídos': 'it.responsavelEmail.equals(email, true)' in employee,
    'Registro de venda verifica permissão': 'repo.temPermissao(actor.email, "registrar_vendas")' in admin,
    'Pausa de anúncio verifica sessão': 'fun setAnuncioAtivo' in admin and 'if (!UsuarioLocalRepository(context).isCeo(actor.email)) return false' in admin,
    'Tela de gestão verifica sessão': 'private fun permitido(): Boolean = SessaoRcar.atual(this)' in ui,
    'Tokens de cargo restritos ao DEV': 'consumirConfirmacaoDev' in (src/'java/com/example/rcarpremium/UsuarioLocalRepository.kt').read_text(),
}
for title, passed in checks.items():
    if not passed: errors.append(f'Verificação de segurança falhou: {title}')
result={'kotlin':len(kt),'xml':len(xml),'activities':len(activities),'ids':len(all_ids),'intent_dependencies_tested':True,'business_checks':checks,'errors':errors}
(root/'AUDITORIA_ESTRUTURAL_v3.5.2.json').write_text(json.dumps(result,indent=2,ensure_ascii=False)+'\n')
print(json.dumps(result,indent=2,ensure_ascii=False))
raise SystemExit(1 if errors else 0)
