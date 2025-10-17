package ping

data class PongResponse(
    val pong: Pong,
    val roundTripMillis: Long
)