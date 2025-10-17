FROM eclipse-temurin:21-jre
WORKDIR /app
COPY . .
RUN ./gradlew installDist
CMD ["./build/install/grpc-kotlin-ping/bin/Server"]
