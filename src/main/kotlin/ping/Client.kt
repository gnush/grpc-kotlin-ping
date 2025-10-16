package ping

import ping.PingGrpcKt.PingCoroutineStub
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.StatusException
import java.io.Closeable
import java.util.concurrent.TimeUnit

class Client(private val channel: ManagedChannel): Closeable {
    private val stub: PingCoroutineStub = PingCoroutineStub(channel)

    suspend fun freshSession(username: String) = makeCall(
        request {
            user = username
            session = Session.FRESH
        }
    )

    suspend fun ping(username: String) = makeCall(
        request {
            user = username
            session = Session.RESUME
        }
    )

    private suspend fun makeCall(request: Request) {
        val pre = System.currentTimeMillis()
        val response = stub.ping(request)
        val post = System.currentTimeMillis()

        println("${request.user}: ${response.message} #${response.count} ${post-pre} ms")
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

    val user1 = System.getenv("USER1") ?: "Foo"
    val user2 = System.getenv("USER2") ?: "Bar"

    /**
     * If the client is started first, retry until the server is up
     */
    var grpcConnectionEstablished = false
    do {
        try {
            client.freshSession(user1)
            grpcConnectionEstablished = true
        } catch (_: StatusException) {
            println("*** Couldn't establish gRPC connection: Retrying in 5s")
            Thread.sleep(5000)
        }
    } while (!grpcConnectionEstablished)

    client.freshSession(user2)

    /**
     * Offset for ping frequency of user2
     * E.g. If set to 2, a ping for user2 will only be performed on each 2nd ping performed for user1
     */
    val user2FrequencyOffset = System.getenv("USER2_FREQ_OFFSET")?.toInt() ?: 2
    var user2FrequencyCounter = user2FrequencyOffset

    while(true) {
        client.ping(user1)
        Thread.sleep(frequency)

        if (--user2FrequencyCounter == 0) {
            user2FrequencyCounter = user2FrequencyOffset
            client.ping(user2)
            Thread.sleep(frequency)
        }
    }
}