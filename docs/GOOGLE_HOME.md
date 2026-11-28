# Ligar à Google Home

A app usa as **Home APIs da Google para Android** (`play-services-home`). Não precisa de servidor:
fala diretamente com a casa Google Home da conta que autorizares. Por agora controla **luzes, fitas
LED e tomadas** (ligar/desligar e brilho) e muda a **cor** das luzes RGB que a aceitem (paleta no cartão).

Tudo é gratuito. Para uso pessoal (até 100 utilizadores de teste) não é preciso registar a app na
Google Home Developer Console.

## SDK no PC (obrigatório para compilar com Google Home)

O SDK **17.x** não está no Maven público. Descarrega o ZIP no portal Home APIs (com sessão Google) e corre:

```bash
chmod +x scripts/install-google-home-sdk.sh
./scripts/install-google-home-sdk.sh ~/Downloads/home.android.sdk_GHP_1_7_1.zip
./gradlew assembleRelease
```

Sem o SDK, o GitHub Actions / CI gera um APK igual (v1.1.0) em que **Demo** e **Home Assistant** funcionam; o botão «Ligar à Google Home» pede para compilar com o SDK no teu PC.

## Requisitos

- Tablet com **Android 10 ou superior**, com sessão iniciada na conta Google da casa.
- Os dispositivos têm de aparecer na app Google Home dessa conta.

## 1. Descobrir o SHA-1 da chave que assina o APK

A autorização da Google só funciona com o APK assinado pela chave registada. Os APKs feitos no teu PC
são assinados com a chave de debug do Android Studio (também o `release`, ver `app/build.gradle.kts`).

No Windows (PowerShell):

```powershell
keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

Ou no Android Studio: painel **Gradle → app → Tasks → android → signingReport**.

Copia a linha `SHA1: XX:XX:...`.

> Um APK feito noutro computador (ou no GitHub Actions) tem outro SHA-1 e a Google responde
> «acesso bloqueado». Gera sempre o APK no mesmo PC, ou regista também esse SHA-1.

## 2. Projeto e ecrã de consentimento no Google Cloud

1. Abre <https://console.cloud.google.com/> e cria um projeto (ex.: `nest-hub-tablet`).
2. **APIs e serviços → Ecrã de consentimento OAuth** (Google Auth Platform):
   - Tipo de utilizador: **Externo**.
   - Nome da app, email de suporte e email do programador: os teus.
   - Não é preciso adicionar âmbitos (scopes).
   - Em **Público-alvo (Audience) → Utilizadores de teste**, junta **o teu email Google**
     (o mesmo do tablet e da Google Home).
3. **APIs e serviços → Credenciais → Criar credenciais → ID de cliente OAuth**:
   - Tipo: **Android**.
   - Nome do pacote: `pt.nesthub.tablet`
   - Impressão digital SHA-1: a do passo 1.

## 3. Ligar na app

1. Instala o APK novo no tablet.
2. **Definições → Fonte da casa → Google Home**.
3. Toca em **Ligar à Google Home**, escolhe a conta e a casa, e aceita.
4. Abre a aba **Casa**: as luzes, LEDs e tomadas aparecem por divisão.

## Problemas comuns

| O que aparece | O que fazer |
| --- | --- |
| «Acesso bloqueado» / erro de OAuth | Confirma o teu email em Utilizadores de teste e que o SHA-1 é o do PC onde geraste o APK. |
| `isAllowStructureChange` + `structureId` null | Actualiza o código (v1.1.1+): o botão já não usa essa combinação. Faz Pull e volta a compilar. |
| Ligada, mas sem dispositivos | Volta a ligar e escolhe a casa certa. Só aparecem dispositivos do tipo luz ou tomada. |
| Um dispositivo não aparece | Alguns dispositivos ligados por «cloud-to-cloud» (apps de outras marcas) podem não estar disponíveis nas Home APIs. Diz qual é para investigarmos. |
| A paleta de cores não aparece numa fita LED | Só aparece com a luz ligada e se ela aceitar tonalidade/saturação nas Home APIs. Luzes só de branco quente/frio não mostram cores. |
| Para mudar de casa ou de conta | Toca outra vez em **Ligar à Google Home**. |

Para retirar o acesso: <https://myaccount.google.com/connections>.
