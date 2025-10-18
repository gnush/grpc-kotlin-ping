A gRPC Ping-Pong application written in Kotlin.

# Components
- Server: A server waiting for ping requests
- Client: A client sending ping requests

#### Ping requests
Ping requests contain a `user` and either want to start a `fresh` or want to `resume` a session.
The response of a ping request is a pong.

#### Pong responses
Pong responses contain a message, the accumulated amount of ping requests of the `user` in the current session and an optional status message.

#### Server
The server will respond to each ping request with a pong response.

If the user wants to resume, without starting a session first, a fresh session will automatically be started.
The response status message acknowledges this process.

The server prints the current sessions on each incoming request to stdout.

#### Client
The client will periodically ping the server.

When configured, it will initiate fresh sessions after a certain amount of requests.

The client will print information about each ping to stdout.

#### Environment Variables
The application can be configured through setting some environment variables.

| Component      | Variable          | Default value | Usage                                                                                                               |
|----------------|-------------------|---------------|---------------------------------------------------------------------------------------------------------------------|
| Client, Server | GRPC_PORT         | 50051         | The port used for the gRPC connection                                                                               |
| Client         | GRPC_HOST         | localhost     | The host to connect to for gRPC calls                                                                               |
| Client         | PING_FREQ_MS      | 500           | The time between consecutive ping requests                                                                          |
| Client         | USERNAME          | Foo           | The name of the user                                                                                                |
| Client         | REFRESH_AFTER     | 0             | Amount of pings needed before a fresh session is requested <br>When set to `0`, the session will never be refreshed |

# Executing via Docker
### Container Setup
The setup includes the gRPC ping application and a docker monitoring.
For the gRPC setup, there are two clients pinging the same server.
The docker monitoring is realized via grafana.

| Container  | Description                                                                                                              |
|------------|--------------------------------------------------------------------------------------------------------------------------|
| Server     | gRPC ping server                                                                                                         |
| Client-1   | gRPC ping client<br>Ping frequency is 10s, otherwise uses the default config                                             |
| Client-2   | gRPC ping client<br>User set to `Bar`, ping frequency set to 7.5s, initiates a fresh session after 9 successful requests |
| Cadvisor   | Provides live resources and performance data of the running containers<br>Exposes port 8080 for usage                    |
| Prometheus | Stores the data provided by Cadvisor as a time series<br>Exposes port 9090 for usage                                     |
| Grafana    | Used to visualize the collected data from prometheus<br>Exposes port 3000 for usage                                      |

### Prerequisites
- docker
- docker-buildx
- docker-compose

### Starting the containers
1. Run `docker compose build`, to build the application image
2. Run `docker compose up -d` to start the container setup in detached mode
3. Run `docker compose logs -f [CONTAINER..]` to view the console output of the specified containers.

#### Drawbacks
For ease of use, the container setup contains some drawbacks:
- The gRPC application is build inside the container, resulting in a higher image size compared to an image using the precompiled binaries.
- The gRPC application is bundled together with the docker monitoring, although they are functionally independent of each other.
  It would be beneficial to separate them.

#### A better setup
1. If the standard setup is running, execute `docker compose down` 
2. Run `./gradlew installDist` to compile the application
3. Follow the `Starting the containers` section and additionally supply the `-f docker-compose-bin.yml` argument to the docker compose calls on steps 1 and 2
4. Run `docker compose -f docker-compose-monitoring.yml up -d`

### View the docker monitoring
1. When the containers are up and running, open http://localhost:3000/d/169cab93-f3d0-4dcb-b2d9-c8e890eb7d13/docker-monitoring to view the docker monitoring set up in Grafana

### Configuring a Grafana dashboard
1. When the containers are up and running, open http://localhost:3000 to open Grafana
2. Go to `Dashboards` → `Import` (Alternatively open http://localhost:3000/dashboard/import directly)
3. Load the Grafana Dashboard ID 193 used for docker monitoring (https://grafana.com/grafana/dashboards/193-docker-monitoring/) [This is the same dashboard as the one predefined]
4. Select Prometheus as the datasource
5. Import

# Executing locally
1. Run `./gradlew installDist`
2. Run `./build/install/grpc-kotlin-ping/bin/Server` to start the server
3. Run `./build/install/grpc-kotlin-ping/bin/Client` from another terminal to start the client

Alternatively you may directly run `./gradlew run Server` and `./gradlew run Client` from two different terminals.