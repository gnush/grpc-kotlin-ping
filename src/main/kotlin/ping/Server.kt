package ping

import io.grpc.Server
import io.grpc.ServerBuilder

class Server(val port: Int) {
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

    private class PingService : PingGrpcKt.PingCoroutineImplBase() {
        val sessions = mutableMapOf<String, Long>()

        override suspend fun ping(request: Request): Pong = when (request.session) {
            Session.FRESH -> {
                sessions[request.user] = 0

                pong { message = "Pong" }
            }
            Session.RESUME -> {
                if (sessions.containsKey(request.user)) {
                    val counter = sessions[request.user]!! + 1L
                    sessions[request.user] = counter
                    pong {
                        message = "Pong"
                        count = counter
                    }
                } else {
                    pong {
                        message = "No active session for '${request.user}' found"
                    }
                }
            }
            Session.UNRECOGNIZED -> pong { message = "Could not recognize '${request.session}'" }
        }
    }
}

fun main() {
    val port = System.getenv("GRPC_PORT")?.toInt() ?: 50051
    val server = Server(port)
    server.start()
    server.blockUntilShutdown()
}