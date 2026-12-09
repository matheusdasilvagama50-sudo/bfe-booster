# BFE Booster — Projeto Android Nativo (Kotlin + Jetpack Compose)

Projeto completo do aplicativo **BFE Booster** desenvolvido em **Kotlin** com **Jetpack Compose**, estruturado para compilação automática via **GitHub Actions** (sem exigir Android Studio) e acompanhado de um site estático responsivo (`website/`) pronto para hospedagem no **Shard Cloud**.

---

## 1. Estrutura do Projeto

- `.github/workflows/build.yml` — Pipeline automatizado de compilação do APK e publicação de artefato.
- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties` — Configuração Gradle / AGP / Kotlin / Compose.
- `app/build.gradle.kts` — Dependências e configuração do módulo Android (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`).
- `app/src/main/AndroidManifest.xml` — Permissões estritamente necessárias, `<queries>` para listagem de apps e serviço de bolha flutuante.
- `app/src/main/java/com/bfe/booster/` — Código-fonte Kotlin (telas Compose, repositório de apps, diagnóstico do aparelho, preferências e `FloatingBubbleService`).
- `app/src/main/res/` — Ícone próprio, tema escuro azul/preto com detalhes em azul neon e strings.
- `website/` — Página de download (`index.html`, `styles.css`, `app.js`, `config.js`).

---

## 2. Como Compilar e Baixar o APK pelo GitHub Actions

1. Crie um repositório no GitHub e envie todos os arquivos da raiz deste projeto (incluindo a pasta `.github/workflows/build.yml`).
2. Acesse a aba **Actions** no seu repositório no GitHub.
3. Selecione o workflow **Build BFE Booster APK**.
4. Caso não inicie automaticamente no push, clique em **Run workflow** (`workflow_dispatch`).
5. Aguarde a conclusão do job `build-apk`.
6. Na página da execução concluída, role até **Artifacts** e baixe `bfe-booster-debug-apk` (contém o `app-debug.apk` instalável no Android).

---

## 3. Como Publicar o Site de Download no Shard Cloud

1. Abra o arquivo `website/config.js`.
2. Altere a propriedade `apkDownloadUrl` para o link direto do seu arquivo `.apk` hospedado no Shard Cloud:
   ```js
   const BFE_CONFIG = {
     appName: "BFE Booster",
     version: "v1.0.0",
     apkDownloadUrl: "https://SEU-DOMINIO-SHARD-CLOUD/caminho/para/bfe-booster.apk"
   };
   ```
3. Publique a pasta `website/` na sua aplicação/serviço no **Shard Cloud** (servindo os arquivos estáticos `index.html`, `styles.css`, `app.js` e `config.js`).

---

## 4. Transparência Técnica e Limitações do Android

- **Diagnóstico honesto:** O BFE Booster lê informações reais do sistema (`ActivityManager.MemoryInfo`, `StatFs`, estado da bateria, informações do dispositivo e permissões), limpa apenas o cache temporário interno do próprio BFE Booster e solicita GC no próprio processo. Ele **não** simula liberação artificial de memória de outros apps nem promete ganhos de FPS sem medição real.
- **Sobreposição e Discord + Roblox:** O Android impede que uma sobreposição embuta ou capture a tela real de outro aplicativo (como o Discord) ou encerre processos de terceiros arbitrariamente. Por isso, o menu flutuante BFE oferece atalhos diretos para **Discord**, **Roblox**, a sequência **Abrir Discord → Roblox**, **Voltar ao BFE Booster** e **Fechar menu**.
