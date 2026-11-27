# Arquitetura — Nest Hub Tablet

## Objetivo

Painel sempre ligado na rede local: meteorologia, agenda, ambiente e **casa inteira** através de uma camada de adaptadores — sem acoplar a UI a marcas.

## Integração com a casa (obrigatório no produto)

| Backend | Papel | Estado |
|---------|--------|--------|
| **Home Assistant** | Ponte principal: REST ` /api/` + WebSocket `/api/websocket`, token long-lived. Luzes, tomadas, clima, estores, câmaras, cenas. | Implementado |
| **Modo demo** | Dispositivos falsos; mesmo contrato que HA. | Implementado |
| **Google Home** | **Tem de estar na arquitetura.** A Google **não** oferece uma API REST aberta equivalente ao HA para controlar todos os dispositivos Nest/GA a partir de uma app Android arbitrária. | Adaptador reservado + notas |
| **MQTT** | Mosquitto + Zigbee2MQTT na LAN (`zigbee2mqtt/#`, comandos em `…/set`). | Implementado (Z2M) |

### Google Home — como vamos integrar (sem inventar APIs)

1. **Via Home Assistant (recomendado hoje)**  
   Com o Google Home ligado ao HA, as entidades Google/Nest aparecem em `GET /api/states` como qualquer outra — o painel controla-os **sem código Google específico**.

2. **Adaptador `GoogleHomeAutomationAdapter` (dedicado)**  
   Implementa o mesmo `HomeAutomationPort`. Quando existir um canal oficial e estável no teu ecossistema (ex.: Matter no Android, APIs Google documentadas para o teu caso de uso), a lógica entra **só neste adaptador** — a UI não muda.

3. **MQTT (Zigbee2MQTT)**  
   Cliente HiveMQ grátis; subscreve estados e publica em `zigbee2mqtt/<nome>/set`. Sem cloud paga.

**Nota de produto:** escolher *Home Assistant* ou *Google Home* nas Definições. Enquanto o adaptador Google estiver em preparação, a app indica configuração via HA ou modo demo.

## Camadas

```
ui/ → presentation/ (ViewModels) → domain/ (modelos, cenas) → HomeAutomationPort
                                      ↓
                    demo | homeassistant | googlehome (stub) | mqtt (z2m)
```

## Segurança

- Token HA: DataStore (nunca em git). Ver `local.properties.example`.
- HTTP cleartext só se o utilizador ativar para HA local (`allowHaCleartext`).

## Offline

- Último estado em memória + Room (cache demo/legacy).
- Comandos HA na LAN não dependem de internet.
- Open-Meteo falha → última previsão em **Room** (`weather_cache`).
- Lembretes → `AlarmManager` + notificação; reagendados no boot.

## Ecrã fixo

- Modo noite, burn-in (offset lento do relógio no ambiente), alvos de toque ≥ 48dp.