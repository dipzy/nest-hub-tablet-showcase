# Nest Hub Tablet

> Versão pública do projeto (v2.1.0, novembro de 2026). O desenvolvimento continua num repositório privado.

Painel Android (Kotlin + Jetpack Compose) para tablet na parede: hora, tempo, agenda, modo ambiente e **casa inteligente** — em **pt-PT**.

**Custo:** projeto pensado para ser **totalmente gratuito** (Open-Meteo, HA/MQTT self-hosted, modo demo). Ver [docs/GRATUITO.md](docs/GRATUITO.md).

## Integração com a casa

| Sistema | Papel |
|---------|--------|
| **Home Assistant** | Ponte principal: REST `/api/` + WebSocket `/api/websocket` (documentação oficial). |
| **Google Home** | Ligação direta com as Home APIs da Google (Android): ligar/desligar, brilho e **cor** de luzes, fitas LED e tomadas, sem servidor. Configuração em [docs/GOOGLE_HOME.md](docs/GOOGLE_HOME.md). |
| **Modo demo** | Dispositivos falsos; mesmo UI sem HA. |

> **Google Home:** precisa de um projeto gratuito no Google Cloud (ecrã de consentimento OAuth + o teu email como utilizador de teste + SHA-1 do PC onde geras o APK). Passo a passo em [docs/GOOGLE_HOME.md](docs/GOOGLE_HOME.md). Requer **Android 10+**.

## Funcionalidades

- Modo ambiente: gradiente conforme hora/tempo, burn-in (relógio com desvio lento), modo noite.
- Painel: *O teu dia*, *Casa* (divisões, estores, câmaras, cenas), *Multimédia*, *Relógio*.
- Cenas: Sair de casa, Jantar, Cinema, Boa noite.
- Open-Meteo (com **cache offline**), calendário Android, temporizadores/alarmes, **lembretes com notificação**.
- Backend **MQTT** (Mosquitto + **Zigbee2MQTT** na LAN).

## Configurar Home Assistant

1. No HA: Perfil → **Tokens de acesso de longa duração** → criar token.
2. Na app: **Definições → Casa inteligente** → backend **Home Assistant**.
3. URL: `http://IP_DO_HA:8123` (rede local).
4. Colar o token → **Guardar ligação HA**.

Sem HA: usa **Demo**.

## Variáveis / segredos

- **Nunca** commits o token. Fica em DataStore no dispositivo.
- Desenvolvimento: copia [local.properties.example](local.properties.example) → `local.properties` (não versionado).

## Estrutura

```
app/src/main/java/pt/nesthub/tablet/
├── data/adapters/     demo | homeassistant | googlehome
├── domain/ports/      HomeAutomationPort
├── domain/scene/      cenas e SceneExecutor
├── ui/                Compose
docs/ARCHITECTURE.md
```

## Build

```bash
export ANDROID_HOME=$HOME/android-sdk
./gradlew assembleDebug testDebugUnitTest
```

APK (recomendado para o tablet): `app/build/outputs/apk/release/app-release.apk`  
Debug: `app/build/outputs/apk/debug/app-debug.apk`

O APK de cada versão fica nos artefactos do [GitHub Actions](https://github.com/dipzy/nest-hub-tablet-showcase/actions) (Android CI).

## Instalar no tablet

Guia passo a passo (USB, launcher, HA, MQTT, permissões): **[docs/INSTALACAO_TABLET.md](docs/INSTALACAO_TABLET.md)**.

Resumo:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Depois define **Nest Hub Tablet** como app da página inicial (botão Home → *Sempre*).

## Diagnóstico: crash ao arrancar com a SDK da Google Home

Com a SDK Google Home 17.12, a app compilava sem erros mas fechava logo ao abrir no tablet.

1. **Reproduzir sem o tablet:** corri o APK num Pixel 5 virtual no **Firebase Test Lab** (teste Robo). Falhou ao fim de 22 s.
2. **Ler o erro:** `NoSuchMethodError: Mutex.unlock$default`, numa tarefa em segundo plano da SDK (`play-services-home@17.12.0`).
3. **Causa:** a SDK foi compilada contra uma versão das `kotlinx-coroutines` feita com Kotlin 2.2, em que esse método passou a estar na própria interface `Mutex`. O projeto tinha a 1.9.0, que não tem esse método.
4. **Correção:** `kotlinx-coroutines` 1.11.0 (feita com Kotlin 2.2.20). Confirmei a versão dentro do APK (`META-INF/kotlinx_coroutines_core.version`).
5. **Verificação:** novo teste no Test Lab num telemóvel e num tablet virtuais, com vários minutos de navegação sem falhas.

## Screenshots

Em breve.

## Testes

- `SceneExecutorTest` — lógica das cenas.
- `HaStateMapperTest` — mapeamento de entidades HA.
- `Zigbee2MqttParserTest` — tópicos MQTT/Zigbee2MQTT.
- `GoogleHomeMappingTest` — conversão de brilho e tipos de dispositivo da Google Home.
- `HomeTileLogicTest` — cartões, resumo, filtro por divisão e paleta de cores da aba Casa.
- `GoogleHomeMappingTest` cobre também a conversão de cor (graus/percentagem ↔ Matter 0–254).

## Como foi construído

Desenvolvido com agentes de programação com IA (Grok e Claude). Defini o produto, a arquitetura e as
regras, orientei e revejo cada alteração e testo-a no tablet.

## Licença

© 2026 Diogo Pereira. Todos os direitos reservados. O código está público para consulta, como portefólio; não pode ser copiado, alterado nem redistribuído sem autorização.
