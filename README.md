# Calistenia

PWA (ClojureScript) que gera o treino diário de calistenia conforme os equipamentos do dia,
respeita cadeias de progressão (avança após 2 sessões na meta, recua após 2 falhas) e registra os treinos.
Funciona offline no PC e no Android; os registros sincronizam via um repositório privado do GitHub.

Referências das progressões (só nomes de degraus/padrões): Convict Conditioning, Overcoming Gravity,
You Are Your Own Gym, Never Gymless, Building the Gymnastic Body, Recommended Routine (r/bodyweightfitness).
Não substitui orientação médica ou profissional.

## Desenvolvimento

```bash
npm install
npm test            # testes unitários (cljs.test em Node)
npm run dev         # shadow-cljs watch app (servir public/ com qualquer servidor estático)
npm run build       # release em public/js
```

Camadas (dependência unidirecional): `data/` → `core/` → `domain/` → `app/`.

Decisões de projeto:
- O degrau atual de cada cadeia é derivado do histórico; o perfil guarda só o nível inicial.
- Cada item registrado guarda um snapshot da prescrição (`:cadeia :degrau :alvo`).
- `:requer` de cada degrau é uma lista de alternativas de equipamento; o equipamento do dia é escolhido na aba Hoje.
- Se o degrau atual não é executável, cai para o maior executável abaixo dele; nunca sobe.
- Exercício deixado em branco é "não realizado": não conta como falha.
- Sessões têm `:id`, `:atualizado-em` e tombstone `:apagado?`; a sincronia une por id e vence o mais recente.
- O treino do dia é determinístico (data + contagem de sessões + equipamento), sem sorteio.

## Publicar e sincronizar

1. Crie dois repositórios: este (público, para o GitHub Pages) e `calistenia-dados` (**privado**, pode estar vazio).
2. Em Settings → Pages deste repositório, escolha **GitHub Actions** como fonte; um push em `main` publica.
3. Crie um token fine-grained restrito ao `calistenia-dados` com permissão **Contents: Read and write**.
4. No app, aba **Ajustes**, informe `usuario/calistenia-dados` e o token (fica só no aparelho).
   Repita no outro aparelho. O app grava `treinos.edn` e mescla por sessão (vence o mais recente).

Limite: a API de conteúdo do GitHub lê arquivos de até 1 MB; para anos de histórico, arquive sessões antigas.
