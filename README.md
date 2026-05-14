# Alive Acknowledgement Demo

This project contains two Java apps:

- `server-app`: Spring Boot starts a Netty TCP server and broadcasts an alive acknowledgement to every connected client at a fixed interval.
- `client-app`: a Java Netty client connects to the server and logs each acknowledgement it receives.

## Requirements

- Java 17+
- Maven 3.9+

## Build

```bash
mvn clean package
```

## Run the Server

```bash
mvn -pl server-app spring-boot:run
```

By default the server listens on `localhost:9090` and sends an acknowledgement every 5 seconds.

You can change this in `server-app/src/main/resources/application.yml`:

```yaml
alive:
  server:
    port: 9090
    acknowledgement-interval: 5s
```

## Run One or More Clients

Open separate terminals and run:

```bash
java -jar client-app/target/client-app-0.0.1-SNAPSHOT.jar localhost 9090
```

Each connected client should log messages similar to:

```text
Server acknowledgement received: ACK serverAlive=true time=2026-05-12T12:00:00Z
```

If the server goes down, the TCP connection closes, or no acknowledgement is received for 15 seconds, the client logs that the server is not alive/reachable from that client.

## How It Works

1. A client connects to the Netty TCP server.
2. The server stores the client channel in `ClientRegistry`.
3. A scheduled Netty task writes `ACK serverAlive=true ...` to every active channel.
4. Netty automatically removes closed channels from the channel group, and the handler also removes channels on disconnect.
