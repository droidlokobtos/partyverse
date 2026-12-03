# Auditoria de integração — snapshot do Google AI Studio

Data: 2026-12-03

## Origem e destino

- Snapshot de origem: ZIP exportado do Google AI Studio, recebido nesta conversa.
- Destino de trabalho: `integration/ai-studio-admin-settings`.
- Base: `feature/webrtc-voice-mesh`.
- A branch `main` não foi alterada.
- Nenhum Pull Request foi mesclado.

## Recursos presentes no snapshot e ausentes na branch de destino

O snapshot contém arquivos que não existem na branch de destino:

- `app/src/main/java/com/example/ui/screens/AdminPanelScreen.kt`
- `app/src/main/java/com/example/viewmodel/AdminViewModel.kt`
- `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`
- `app/src/main/java/com/example/data/PartyPreferencesRepository.kt`
- `app/src/main/java/com/example/ui/components/HomeArcadeGrid.kt`

O snapshot também amplia `Models.kt`, `PartyRepository.kt`, `MainActivity.kt` e `firestore.rules` para implementar administração, preferências locais, moderação, configuração global e auditoria.

## Incompatibilidades observadas

Os arquivos centrais não são intercambiáveis por cópia direta:

- O `MainActivity.kt` do destino já integra Firebase Remote Config, navegação de salas e a tela de áudio WebRTC. A versão do snapshot tem uma estrutura de overlays diferente e integra Settings/Admin.
- O `PartyRepository.kt` do destino contém a implementação de assentos e consultas de salas mais recente; a versão do snapshot acrescenta métodos administrativos, mas não contém a implementação WebRTC.
- O `Models.kt` do destino não contém os modelos administrativos do snapshot.
- `SettingsScreen.kt` depende de DataStore Preferences e de campos de configurações locais que precisam ser ligados ao ViewModel atual.
- `AdminPanelScreen.kt` e `AdminViewModel.kt` dependem de modelos, métodos do repositório, rotas e regras Firestore que ainda não existem na branch de destino.

## Segurança: pontos que precisam ser corrigidos antes de habilitar o painel administrativo

1. O snapshot usa uma identidade administrativa primária fixa no código cliente e nas regras Firestore. A autorização não deve depender apenas de um endereço de e-mail embutido no APK.
2. As regras do snapshot permitem que um administrador delegado exclua o registro de outro administrador. A hierarquia precisa ser restringida para que apenas o administrador primário possa conceder/revogar outros administradores, conforme a política do produto.
3. A configuração global e as ações de moderação devem continuar protegidas no servidor pelas regras Firestore; ocultar botões no cliente não é controle de acesso suficiente.
4. As regras do snapshot não incluem as regras de sinalização WebRTC que já existem no destino e contêm a versão antiga da validação de assentos. Não substituir `firestore.rules` por essa versão.
5. A sincronização de `platformConfig` com Firebase Remote Config precisa ser definida sem sobrescrever os parâmetros remotos de anúncio já implementados.

## Estratégia aprovada para esta branch

1. Integrar primeiro as preferências locais (DataStore) de forma isolada.
2. Portar os modelos e serviços administrativos para a arquitetura atual, mantendo os recursos de salas/assentos/WebRTC.
3. Reescrever a autorização administrativa para uma hierarquia segura e adicionar testes de regras para cada operação.
4. Integrar as telas Settings/Admin à navegação atual, sem substituir a estrutura de navegação existente.
5. Executar testes do Firestore Emulator e compilação Android antes de abrir/atualizar PR.

## Estado

Esta auditoria não importa ainda os arquivos Kotlin do snapshot. Nenhum arquivo funcional foi substituído. O backup original permanece separado e a branch é isolada para o trabalho de integração.
