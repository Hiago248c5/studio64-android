# Studio 64 Player para Android

Joga no celular os hacks de Super Mario 64 feitos no **Studio 64, de supermochi64**, com
controles de toque. *(English below.)*

O Studio 64 roda o jogo de verdade (sm64ex compilado para WebAssembly). O app roda esse mesmo
motor num WebView em tela cheia, com analógico na tela, botões, controle Bluetooth e 10 idiomas.

Este repositório tem só o app Android. O Studio 64 em si fica no repositório oficial,
[supermochi64/studio64](https://github.com/supermochi64/studio64), e é baixado de lá na hora de
compilar o jogo.

## O que precisa

| | |
|---|---|
| **Sua ROM** | Super Mario 64, versão **USA** (`.z64`, `.n64`, `.v64` ou zipada). Não vem com nada daqui. |
| **Uma conta no GitHub** | Grátis. É onde o jogo é compilado na nuvem, se você não tem PC. |
| **Android 7.0 ou mais novo** | Com o WebView/Chrome atualizado. |

O motor do jogo é feito **da sua ROM**, uma vez. Ele contém código e gráficos da Nintendo, então
nunca vem pronto no APK público e nunca deve ser publicado.

## Sem PC: seu APK pessoal, feito na nuvem (pelo celular)

1. **Faça uma cópia privada deste repositório.** No navegador do celular, abra
   `github.com/new/import`, cole `https://github.com/Hiago248c5/studio64-android` e marque **Private**.
   Ou use **Use this template → Create a new repository → Private**.
   Um fork comum não serve: fork de repositório público é sempre público.
2. **Envie sua ROM.** Na sua cópia privada, abra a pasta `rom/` e use **Add file → Upload files**.
   (Ou, em vez disso, crie o secret `SM64_ROM_URL` com um link privado de download da ROM:
   *Settings → Secrets and variables → Actions*.)
3. **Rode a compilação.** Aba **Actions** → ative os workflows se ele pedir → **Personal APK
   (needs your ROM)** → **Run workflow**. Leva uns 20-40 minutos.
4. **Baixe e instale.** Abra a execução que terminou e baixe **Studio64-Personal-APK** em
   *Artifacts*. Dentro do .zip está o `Studio64-Personal.apk`. Instale (permita "instalar apps
   desconhecidos").

O APK pessoal já vem com o jogo original e os hacks de exemplo do Studio 64. Ele instala ao lado
do player público e é só seu: não compartilhe.

## Com PC

No Studio 64, use **Share → Playable game** e importe o `nome-playable.zip` no app (botão
**Importar**, ou "Abrir com"). Também dá para jogar direto do PC pelo Wi‑Fi
(`HOST=0.0.0.0 ./start-studio64.sh`, botão **Jogar do PC**).

## Hacks de outras pessoas

Depois que o app tem o motor (APK pessoal, ou um jogo importado), qualquer **`.s64hack`** pode
ser importado e jogado. Arquivos `.s64hack` não têm nada da Nintendo, então podem ser
compartilhados à vontade.

## Controles

| Na tela | N64 |
|---|---|
| Analógico (aparece onde o polegar encosta, metade esquerda) | Analógico, com intensidade |
| A / B / Z | A / B / Z (dá para deslizar o dedo de A para B) |
| ▲ ▼ ◀ ▶ amarelos | Botões C (câmera) |
| R / START | R (modo da câmera) / Start (pausa) |
| ⚙ | Tamanho, opacidade, vibração, modo do analógico |
| Voltar do Android | Lista de fases; na lista, volta para a biblioteca |

Controle Bluetooth funciona; os botões na tela somem quando um é conectado. O idioma é o do
sistema, ou o escolhido na tela inicial (Português, English, Español, Français, Deutsch,
Italiano, Русский, 日本語, 简体中文, 한국어).

## Compilar o APK público

- **GitHub:** o workflow **Android APK (public)** roda a cada mudança em `android/`. Uma tag
  `android-v1.1` publica o APK nos Releases.
- **Android Studio / Gradle:** `gradle -p android :app:assembleRelease` (Gradle 8.7, JDK 17).
- **Sem Gradle:** `android/tools/build_apk.sh <build-tools> <android.jar> <keystore> <senha>`, só com
  aapt2, d8, zipalign e apksigner. O código Java evita classes internas e anônimas de propósito,
  porque o d8 do build-tools 34 rodando no JDK 21 quebra com elas.

## Arquivos

- `android/app/src/main/java/net/studio64/player/`: `MainActivity` (WebView), `PageClient` (serve as
  páginas), `Importer` (jogos jogáveis, `.s64hack`, o pacote da nuvem), `JsBridge`, `Strings`
- `android/app/src/main/assets/touch/touch.js`: controles de toque e o gamepad virtual
- `android/app/src/main/assets/launcher/`: a biblioteca e as traduções (`i18n.js`)
- `android/tools/cloud_build.mjs`: compila o Studio 64 sem tela a partir da ROM e monta o pacote
- `.github/workflows/personal-apk.yml`: o APK pessoal (repositório privado + ROM)
- `.github/workflows/android-apk.yml`: o APK público (sem jogo)

## Legal

O APK público não contém nada da Nintendo. O APK pessoal e os jogos importados são feitos da
**sua própria ROM** e contêm código, gráficos e sons da Nintendo: jogue você mesmo, não publique.
Studio 64 é um projeto de **supermochi64** sob licença MIT. Este é um projeto de fãs, sem
ligação com a Nintendo.

---

# Studio 64 Player for Android (English)

Plays Super Mario 64 hacks made with **Studio 64, by supermochi64**, on your phone, with touch
controls, Bluetooth controllers and 10 languages.

**You need:** your own Super Mario 64 ROM (USA), a free GitHub account if you have no PC, and
Android 7.0+. The game engine is built **from your ROM** once; it contains Nintendo's code and
assets, so it is never in the public APK and must never be published.

**No PC (personal APK, built in the cloud from your phone):**
1. Make a **private** copy of this repository: **Use this template → Private**, or
   `github.com/new/import` with this repository's address and **Private** (a fork of a public
   repository is always public).
2. Upload your ROM into the `rom/` folder (**Add file → Upload files**), or set the secret
   `SM64_ROM_URL` to a private download link.
3. **Actions → Personal APK (needs your ROM) → Run workflow** (20-40 minutes).
4. Download **Studio64-Personal-APK** from the run's *Artifacts* and install the APK inside.

**With a PC:** in Studio 64, **Share → Playable game**, then import the zip in the app.

**Other people's hacks:** once the app has the engine, any `.s64hack` can be imported and played.
`.s64hack` files contain nothing from Nintendo and can be shared freely.

Studio 64 is a project by **supermochi64** (MIT license). This is a fan project, not affiliated
with Nintendo.
