package ping

import ping.PingGrpcKt.PingCoroutineStub
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.StatusException
import java.io.Closeable
import java.util.concurrent.TimeUnit

class Client(private val channel: ManagedChannel): Closeable {
    private val stub: PingCoroutineStub = PingCoroutineStub(channel)

    suspend fun freshSession(username: String) = getResponse(
        request {
            user = username
            session = Session.FRESH
        }
    )

    suspend fun ping(username: String): PongResponse? = getResponse(
        request {
            user = username
            session = Session.RESUME
        }
    )

    private suspend fun getResponse(request: Request): PongResponse? {
        val pre = System.currentTimeMillis()
        val response = makeCall(request)
        val post = System.currentTimeMillis()

        return if (response != null) PongResponse(pong = response, roundTripMillis = post-pre) else null
    }

    private suspend fun makeCall(request: Request): Pong? = try {
        stub.ping(request)
    } catch (e: StatusException) {
        println("*** Error while making gRPC call (${e.message})")
        null
    }

    override fun close() {
        channel.shutdown().awaitTermination(10, TimeUnit.SECONDS)
    }
}

suspend fun main() {
    val host = System.getenv("GRPC_HOST") ?: "localhost"
    val port = System.getenv("GRPC_PORT")?.toInt() ?: 50051
    val channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build()
    val client = Client(channel)

    val frequency = System.getenv("PING_FREQ_MS")?.toLong() ?: 500L
    val user = System.getenv("USERNAME") ?: "Foo"
    val refreshSessionEach = System.getenv("REFRESH_AFTER")?.toLong() ?: 0L
    var last: Pong? = null

    while(true) {
        val response =
            if(refreshSessionEach != 0L && (last?.count ?: -1) >= refreshSessionEach)
                client.freshSession(user)
            else
                client.ping(user)

        if (response != null) {
            last = response.pong
            printResponse(user, response)
        }

        Thread.sleep(frequency)
    }
}

private fun printResponse(user: String, response: PongResponse) {
    val status = if (response.pong.hasStatus()) "(${response.pong.status})" else ""
    println("$user: ${response.pong.message} #${response.pong.count} ${response.roundTripMillis} ms\t$status")
}