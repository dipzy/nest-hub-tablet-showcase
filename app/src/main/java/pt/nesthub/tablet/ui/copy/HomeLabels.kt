package pt.nesthub.tablet.ui.copy

import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.HomeConnectionState

/** Textos sem abreviações técnicas (HA, MQTT, backend). */
object HomeLabels {
    fun sourceTitle(backend: HomeBackend): String =
        when (backend) {
            HomeBackend.DEMO -> "A experimentar — dispositivos de exemplo"
            HomeBackend.HOME_ASSISTANT -> "A tua casa — Home Assistant"
            HomeBackend.GOOGLE_HOME -> "A tua casa — Google Home"
            HomeBackend.MQTT -> "Luzes Zigbee na rede local"
        }

    fun sourceChip(backend: HomeBackend): String =
        when (backend) {
            HomeBackend.DEMO -> "Modo exemplo"
            HomeBackend.HOME_ASSISTANT -> "Casa real"
            HomeBackend.GOOGLE_HOME -> "Google Home"
            HomeBackend.MQTT -> "Zigbee local"
        }

    fun sourcePickerLabel(backend: HomeBackend): String =
        when (backend) {
            HomeBackend.DEMO -> "Experimentar"
            HomeBackend.HOME_ASSISTANT -> "Casa real"
            HomeBackend.GOOGLE_HOME -> "Google Home"
            HomeBackend.MQTT -> "Zigbee local"
        }

    fun sourcePickerHelp(backend: HomeBackend): String =
        when (backend) {
            HomeBackend.DEMO -> "Vês luzes e cenas fictícias. Ideal para conhecer o painel."
            HomeBackend.HOME_ASSISTANT ->
                "Liga ao servidor Home Assistant na tua rede — o programa que controla os teus dispositivos."
            HomeBackend.GOOGLE_HOME ->
                "Usa diretamente a tua casa Google Home: luzes, LEDs e tomadas, sem servidor."
            HomeBackend.MQTT ->
                "Para quem usa Mosquitto + Zigbee2MQTT. Avançado; a maioria usa Casa real."
        }

    fun connectionLine(state: HomeConnectionState): String =
        when (state) {
            HomeConnectionState.CONNECTED -> "Ligação: OK"
            HomeConnectionState.CONNECTING -> "Ligação: a estabelecer…"
            HomeConnectionState.RECONNECTING -> "Ligação: a reconectar…"
            HomeConnectionState.REQUIRES_SETUP -> "Ligação: falta configurar"
            HomeConnectionState.ERROR -> "Ligação: erro"
            HomeConnectionState.DISCONNECTED -> "Ligação: desligado"
        }

    fun emptyDevicesMessage(backend: HomeBackend): String =
        when (backend) {
            HomeBackend.DEMO -> "Sem exemplos (reinicia a app)."
            HomeBackend.HOME_ASSISTANT ->
                "Nenhum dispositivo encontrado. No Home Assistant, confirma que tens luzes ou tomadas visíveis e que o endereço e o código de acesso estão certos."
            HomeBackend.MQTT ->
                "Nenhum dispositivo Zigbee encontrado. Confirma o endereço do servidor na rede (Mosquitto) nas Definições."
            HomeBackend.GOOGLE_HOME ->
                "Nenhuma luz ou tomada encontrada. Confirma que autorizaste a casa certa em Definições → Google Home."
        }
}