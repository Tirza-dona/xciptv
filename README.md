# BOB-TV — app Android TV / Fire TV / TV Box (teste v1)

App próprio em Kotlin + ExoPlayer. Login Xtream (servidor, usuário, senha),
categorias e conteúdo ao vivo, filmes e séries com episódios — tudo do
provedor que for conectado. O volume de conteúdo é o da assinatura que
você entrar pra testar: o app não embute lista própria (lista embutida
expira, é bloqueada e não é sua).

## Montar o APK pelo GitHub (grátis, 5 min)

1. Extraia este pacote.
2. No repo `xciptv`, suba **os arquivos deste pacote** mantendo as pastas
   (na raiz: `settings.gradle.kts`, `build.gradle.kts`, `app/`, e
   `.github/workflows/build-apk.yml`).
3. Ao subir, o GitHub Actions roda sozinho (aba **Actions**). Verde =
   construiu.
4. Abra o run concluído → em **Artifacts** baixe `bob-tv-debug-apk`
   (zip) → extraia → pegue o `.apk`.

Se der vermelho: abra o run, copie a primeira mensagem de erro e cole na
conversa comigo que eu corrijo o arquivo e você sobe de novo.

## Instalar pra testar

- **Fire TV/Stick:** app Downloader → URL do APK (suba o APK num link seu,
  ex: GitHub Release ou upload) → instalar. Ou ADB pelo PC.
- **TV Box Android:** pendrive com o APK + gerenciador de arquivos, ou
  Downloader igual acima.
- Libere "fontes desconhecidas" quando pedir.

## Primeiro uso

1. Abra o BOB-TV — a abertura toca o anjo (vídeo `res/raw/bob_intro.mp4`,
   MP4 H.264 1280×720, fundo preto) e entra sozinha; OK/voltar pula.
2. Servidor (ex: `http://1.2.3.4:8080`), usuário e senha da assinatura
   de teste → **CONECTAR**.
3. Controle: setas navegam, OK seleciona, voltar retorna.

## Limites honestos da v1

- Sem guia EPG, sem favoritos ainda, sem importar M3U (só login Xtream).
- APK de teste (debug, sideload) — versão assinada pra cliente é a v2.
- Canais do provedor variam: se um canal não abre, costuma ser o servidor
  dele, não o app.
