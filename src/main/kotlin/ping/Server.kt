package ping

import io.grpc.Server
import io.grpc.ServerBuilder
import java.util.concurrent.ConcurrentHashMap

class Server(val port: Int) {
    val sessions = ConcurrentHashMap<String, Long>()

    val server: Server = ServerBuilder
        .forPort(port)
        .addService(PingService())
        .build()

    fun start() {
        server.start()

        println("*** gRPC Server started, listening on $port")

        Runtime.getRuntime().addShutdownHook(
            Thread {
                println("*** shutting down gRPC server (JVM shutting down)")
                this.stop()
            }
        )
    }

    private fun stop() {
        server.shutdown()
    }

    fun blockUntilShutdown() {
        server.awaitTermination()
    }

    private fun printSessionStatus() {
        println("sessions = $sessions")
    }

    inner class PingService : PingGrpcKt.PingCoroutineImplBase() {
        val initialCount = 1L

        override suspend fun ping(request: Request): Pong = when (request.session) {
            Session.FRESH -> {
                val (userCount, statusMessage) = freshSession(request.user)
                printSessionStatus()

                pong {
                    message = "Pong"
                    count = userCount
                    status = statusMessage
                }
            }
            Session.RESUME -> {
                val (userCount, statusMessage) = resumeSession(request.user)
                printSessionStatus()

                pong {
                    message = "Pong"
                    count = userCount
                    if (statusMessage != null) { status = statusMessage }
                }
            }
            Session.UNRECOGNIZED -> pong { status = "Could not recognize '${request.session}'" }
        }

        fun freshSession(user: String): Pair<Long, String> {
            sessions[user] = initialCount
            return Pair(initialCount, "fresh")
        }

        fun resumeSession(user: String): Pair<Long, String?> = if (sessions.containsKey(user)) {
            sessions[user] = sessions[user]!! + 1L
            Pair(sessions[user]!!, null)
        } else {
            sessions[user] = initialCount
            Pair(initialCount, "No active session found, starting fresh")
        }
    }
}

fun main() {
    val port = System.getenv("GRPC_PORT")?.toInt() ?: 50051
    val server = Server(port)
    server.start()
    server.blockUntilShutdown()
}