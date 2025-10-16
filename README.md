A gRPC Ping-Pong application written in Kotlin.

# Components
- Server: A server waiting for ping requests
- Client: A client sending ping requests

#### Ping requests
Ping requests contain a `user` and either want to start a `fresh` or want to `resume` an existing session.
The response of a ping request is a pong.

#### Pong responses
Pong responses contain a message and the accumulated amount of ping requests of the `user` in the current session.

#### Server
The server will respond to each ping request with a pong response.
The response message will acknowledge, when a user tries to resume a session that hasn't been started yet.

#### Client
The client will initiate fresh sessions for users `Foo` and `Bar`,
then it will periodically ping in the same session for user `Foo`.
After each second ping for user `Foo`, a ping for user `Bar` will be initiated.

#### Environment Variables
The application can be configured through setting some environment variables.

| Variable          | Default value | Use                                                                    |
|-------------------|---------------|------------------------------------------------------------------------|
| GRPC_PORT         | 50051         | The port used for the gRPC connection                                  |
| GRPC_HOST         | localhost     | The host to connect to for gRPC calls                                  |
| PING_FREQ_MS      | 500           | The time between consecutive ping requests                             |
| USER1             | Foo           | The name of the first user                                             |
| USER2             | Bar           | The name of the second user                                            |
| USER2_FREQ_OFFSET | 2             | The difference in frequency between pings of the first and second user |

# Executing via Docker
### Prerequisites
- docker
- docker-buildx
- docker-compose

## Starting the containers
1. Run `docker compose up -d` to start the application
2. Run `docker compose logs -f` to view the console output of the container setup

# Executing locally
1. Run `./gradlew installDist`
2. Run `./build/install/grpc-kotlin-ping/bin/Server` to start the server
3. Run `./build/install/grpc-kotlin-ping/bin/Client` from another terminal to start the client

Alternatively you may directly run `./gradlew run Server` and `./gradlew run Client` from two different terminals