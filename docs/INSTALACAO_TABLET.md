# Guia de instalação no tablet

Painel **Nest Hub Tablet** em modo parede: Android 8+ (API 26), Wi‑Fi na mesma rede que Home Assistant / MQTT, orientação landscape recomendada.

## 1. Requisitos

| Item | Detalhe |
|------|---------|
| Tablet | Android 8.0 ou superior |
| Rede | Wi‑Fi estável; para casa inteligente, mesma LAN que o HA ou broker MQTT |
| PC (opcional) | Cabo USB + `adb` para instalar sem Play Store |
| Conta / subscrições | **Nenhuma** — ver [GRATUITO.md](GRATUITO.md) |

## 2. Obter o APK

### Opção A — Descarregar (sem compilar) — recomendado no Windows

**Release (mais simples):**

1. Abre **[Releases · nest-hub-tablet](https://github.com/dipzy/nest-hub-tablet-showcase/releases)**.
2. Descarrega o ficheiro **`nest-hub-tablet-v1.0.0-debug.apk`** (ou o APK do release mais recente).
3. Passa para o tablet com **Google Drive / USB / Telegram** (evita email — costuma corromper).

**Alternativa — GitHub Actions** (só se o workflow estiver verde):

1. [Actions](https://github.com/dipzy/nest-hub-tablet-showcase/actions) → **Android CI** → **Artifacts** → `app-debug-apk`.

> Se todos os workflows falharem em poucos segundos, o repositório pode não ter minutos de Actions (repo privado). Usa sempre o **Release** acima.

### Opção B — Compilar no PC (com o código)

```bash
git clone https://github.com/dipzy/nest-hub-tablet-showcase.git
cd nest-hub-tablet
export ANDROID_HOME=$HOME/Android/Sdk   # ajusta ao teu SDK
./gradlew assembleDebug
```

APK gerado:

`app/build/outputs/apk/debug/app-debug.apk`

**Windows (CMD ou PowerShell), na pasta do projeto:**

```bat
git clone https://github.com/dipzy/nest-hub-tablet-showcase.git
cd nest-hub-tablet
gradlew.bat assembleDebug
```

(Requer Java 17 e Android SDK — o mais simples no Windows é **Android Studio**: *Open project* → *Build* → *Build APK(s)*.)

> É um build **debug**, adequado a uso doméstico. Para uso diário na parede não precisas de Play Store.

## 3. Preparar o tablet (USB)

1. **Definições → Sobre o tablet** → toca 7× em *Número da compilação* (ativar opções de programador).
2. **Definições → Opções de programador** → **Depuração USB** = ligado.
3. Liga o cabo ao PC. No tablet, aceita **Permitir depuração USB**.

Confirma ligação:

```bash
adb devices
```

Deve aparecer o dispositivo como `device` (não `unauthorized`).

## 4. Instalar a app

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`-r` substitui uma instalação anterior mantendo dados (definições, token, lembretes).

**Atualizar** depois de um `git pull` + novo build:

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 5. Definir como ecrã inicial (launcher)

1. Abre a app **Nest Hub Tablet** uma vez.
2. **Definições** (dentro da app) → **Definir como ecrã inicial**.
3. No diálogo do Android → **Nest Hub Tablet** → **Sempre**.

Alternativa: botão **Home** do tablet (se a opção acima já tiver sido usada).

Se não aparecer o diálogo:

- **Definições → Apps → Apps predefinidas → App da página inicial** → Nest Hub Tablet.

A app declara categoria `HOME`; ao ficar como predefinida, ao ligar o tablet entras direto no painel.

### Tablet sempre ligado

Na app: **toque no ecrã → Definições** (ícone/área de definições no fluxo da app):

- **Manter ecrã ligado** — recomendado na parede.
- **Tempo de inatividade** — minutos até voltar ao **modo ambiente** (relógio grande).

No Android (opcional):

- Opções de programador → **Manter ativo** (com USB) — só útil em montagem.
- **Definições → Bateria** → exclusão de otimização para esta app, para não matar HA/WebSocket em segundo plano.

## 6. Primeira utilização

| Gesto | Acção |
|--------|--------|
| Modo ambiente (relógio) | Ecrã predefinido após timeout |
| Toque no ecrã | Abre o **painel** (dashboard) |
| Inactividade | Volta ao modo ambiente |

Separadores: **O teu dia**, **Casa**, **Multimédia**, **Relógio**.

## 7. Casa inteligente

### Modo Demo (sem servidor)

**Definições → Casa inteligente → Demo** — dispositivos de exemplo, offline, para experimentar o UI.

### Home Assistant (recomendado)

1. No servidor HA: **Perfil** (canto inferior esquerdo) → **Tokens de acesso de longa duração** → criar token → copiar.
2. Na app: **Definições → Casa inteligente** → backend **Home Assistant**.
3. **URL:** `http://IP_DO_HA:8123` (ex. `http://192.168.1.50:8123`).
   - Usa o IP **local**, não só o nome DNS, se tiveres dúvidas na rede.
   - HTTP na LAN é normal; a app permite cleartext para HA local.
4. Cola o **token** → **Guardar ligação HA**.
5. Abre **Casa** — divisões e dispositivos vêm do HA (REST + WebSocket).

**Google Home / Nest:** sincroniza com o HA; não precisas do backend "Google Home" na app.

**Problemas comuns**

| Sintoma | Verificar |
|---------|-----------|
| Não liga | Tablet e HA na mesma Wi‑Fi; URL com `http://` e porta `8123` |
| Token inválido | Novo token no HA; guardar outra vez nas Definições |
| Só HTTP | Firewall do HA a aceitar LAN |

### MQTT (Zigbee2MQTT)

1. **Definições → Casa inteligente → MQTT**.
2. **Broker:** `tcp://IP_DO_MOSQUITTO:1883`.
3. **Guardar MQTT**.
4. Zigbee2MQTT deve publicar estados em `zigbee2mqtt/<nome>` (padrão). A app subscreve `zigbee2mqtt/#`.

Comandos vão para `zigbee2mqtt/<nome>/set`. Cenas globais continuam mais fáceis via HA.

## 8. Permissões opcionais

| Função | Onde activar |
|--------|----------------|
| **Lembretes (notificação)** | Aceita quando a app pede *Notificações* (Android 13+). Cria lembretes em **Relógio**. |
| **Calendário** | **O teu dia** → botão para permitir leitura do calendário. |
| **Multimédia** | Ver secção **15** (obrigatório «definições restringidas» se instalaste fora da Play Store). |
| **Alarmes exactos** | Alguns fabricantes pedem permissão *Alarmes e lembretes* nas definições do sistema — necessário para alarmes/lembretes à hora certa. |

## 9. Meteorologia e offline

- Escolhe a cidade em **Definições → Meteorologia**.
- Precisas de internet para atualizar; sem rede mostra a **última previsão guardada** no tablet.

## 10. Modo noite e ambiente

Em **Definições**:

- **Modo noite** / escurecer — menos luminosidade à noite.
- **Fotografia do ambiente** — imagem ou slideshow no modo ambiente.

## 11. Kiosk “leve” (casa, não empresarial)

A app **não** implementa Device Owner corporativo. Para um tablet na cozinha:

1. Define **Nest Hub Tablet** como launcher (passo 5).
2. Desinstala ou desactiva outros launchers se o fabricante permitir.
3. Mantém **ecrã ligado** nas definições da app.
4. (Opcional) Modo **fixação de ecrã** / convidado do fabricante — varia por marca (Samsung, Lenovo, etc.).

## 12. Capturas para documentação

Com o tablet ligado por USB:

```bash
adb exec-out screencap -p > ambiente.png
```

Guarda em `docs/screenshots/` no repositório se quiseres partilhar o setup.

## 13. Resolução de problemas

### O tablet bloqueia no «Queres instalar esta app?»

Muito comum em tablets baratos ou quando o APK vem **por email** (ficheiro corrompido) ou quando o sistema detesta instalar **launchers** directamente.

1. **Não uses email** — descarrega do [GitHub Actions](https://github.com/dipzy/nest-hub-tablet-showcase/actions) (artifact) ou copia por **USB** / **Google Drive**.
2. Confirma o tamanho do ficheiro: **~23 MB** (`app-debug.apk`). Se for muito menor, está estragado.
3. **Play Protect (bloqueio «app blocked»):** ver secção **14** abaixo — é esperado com APK feita em casa; podes instalar na mesma após confirmar.
4. **Instala pelo PC** (evita o ecrã que trava):
   ```bat
   adb install -r app-debug.apk
   ```
5. Versões **novas da app** (após este guia) instalam como app normal; depois, na app: **Definições → Definir como ecrã inicial**.

| Problema | Sugestão |
|----------|-----------|
| `adb: device unauthorized` | Desliga/liga USB; aceita a chave RSA no tablet |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | `adb uninstall pt.nesthub.tablet` e instala de novo (perdes dados locais) |
| App não volta ao ambiente | Aumenta o timeout ou confirma que não estás em Definições |
| HA cai após horas | Bateria → sem optimização; Wi‑Fi “sempre ligado” |
| MQTT sem dispositivos | Confirma Z2M a publicar; testa com cliente MQTT noutro PC |

## 14. Checklist rápido

- [ ] APK instalado  
- [ ] Launcher predefinido = Nest Hub Tablet  
- [ ] Ecrã ligado activado  
- [ ] Cidade da meteorologia  
- [ ] HA **ou** MQTT **ou** Demo  
- [ ] Notificações (lembretes)  
- [ ] Calendário / multimédia se precisares  

Mais arquitectura: [ARCHITECTURE.md](ARCHITECTURE.md).

## 14. Google Play Protect — «App blocked»

Esta app **não vem da Play Store**. É um painel **teu**, instalado manualmente. O Play Protect vê permissões como calendário, alarmes e acesso a notificações (multimédia) e mostra o aviso de fraude — **não significa que o código seja malicioso**; significa que a Google não a «conhece».

### Instalar na mesma (recomendado)

1. No ecrã **App blocked**, toca em **More details** / **Mais detalhes**.
2. Toca **Install anyway** / **Instalar na mesma** (ou **Don't install** não — volta e escolhe instalar).
3. Se não aparecer: **Definições → Google → Security and privacy → Play Protect → Settings** (⚙) → desliga temporariamente **Scan apps with Play Protect**, instala, volta a ligar.

### Marca / Samsung

- **Definições → Biometrics and security → Google Play Protect** → ⚙ → analisar apps desligado temporariamente.

### Xiaomi / HyperOS

- **Definições → Passwords & security → Google Play Protect** → desactiva verificação temporariamente.

### Porque pedimos essas permissões

| Permissão | Uso na app |
|-----------|------------|
| Calendário | Mostrar o teu dia no painel |
| Notificações | Lembretes e avisos no tablet |
| Acesso a notificações (opcional) | Play/pause da música (Spotify, etc.) |
| Internet | Tempo (Open-Meteo) e Home Assistant na LAN |
| Alarmes | Despertadores e lembretes à hora |

Código aberto: [github.com/dipzy/nest-hub-tablet-showcase](https://github.com/dipzy/nest-hub-tablet-showcase).

### Confiança

Instala só a APK do **Release oficial** do repositório (ex. `v1.0.0-debug`), não cópias de email desconhecidas.

## 15. Multimédia — «Restricted setting»

No **Android 13+**, apps instaladas **manualmente** (não Play Store) não podem activar permissões sensíveis até desbloqueares:

### Passos (Pixel / Android puro)

1. **Definições → Apps → Nest Hub Tablet**
2. Canto superior **⋮** (três pontos)
3. **Allow restricted settings** / **Permitir definições restringidas**
4. **Definições → Apps → Acesso a notificações** (ou *Special app access* → *Notification access*)
5. Liga **Nest Hub Tablet**
6. Na app: separador **Multimédia** — deve mostrar o que está a tocar

### Samsung

**Definições → Apps → Nest Hub Tablet → ⋮ → Permitir definições restringidas**

### Se o menu ⋮ não existir

**Definições → Apps → Nest Hub Tablet → Acesso especial** → activa o que aparecer para notificações.

### Não precisas disto para o resto

Casa, tempo, alarmes e lembretes **não** dependem desta permissão. Só os botões play/pause na app de música (Spotify, etc.).