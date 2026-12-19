package ha.homenative.core.model

sealed interface EntityAction {
    data object Toggle : EntityAction

    data class SetBrightness(val brightness: Int) : EntityAction

    data class SetColorTemperature(val kelvin: Int) : EntityAction

    data class SetColor(val hue: Double, val saturation: Double) : EntityAction

    data object OpenCover : EntityAction

    data object CloseCover : EntityAction

    data object StopCover : EntityAction

    data class SetCoverPosition(val position: Int) : EntityAction

    data object Press : EntityAction

    data class SetTemperature(val temperature: Double) : EntityAction

    data class SetHvacMode(val mode: String) : EntityAction
}
