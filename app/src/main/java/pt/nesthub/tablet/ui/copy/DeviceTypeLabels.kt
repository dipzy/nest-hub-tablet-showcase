package pt.nesthub.tablet.ui.copy

import pt.nesthub.tablet.domain.model.DeviceType

fun deviceTypeLabelPt(type: DeviceType): String =
    when (type) {
        DeviceType.LIGHT -> "Luzes"
        DeviceType.OUTLET -> "Tomadas"
        DeviceType.THERMOSTAT -> "Clima"
        DeviceType.COVER -> "Estores"
        DeviceType.CAMERA -> "Câmaras"
        DeviceType.SCENE -> "Cenas"
    }

val homeFilterableTypes =
    listOf(
        DeviceType.LIGHT,
        DeviceType.OUTLET,
        DeviceType.THERMOSTAT,
        DeviceType.COVER,
        DeviceType.CAMERA,
    )