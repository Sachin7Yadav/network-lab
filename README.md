# Kafka network lab

Why can a client reach a bootstrap server and still fail to connect to the broker?

This lab isolates one idea behind Kafka’s `advertised.listeners` using two Java programs and plain TCP. The client makes **two connections**. You choose the first address on the command line. The broker supplies the second address based on which listener accepted the first connection.

## Try both listeners

Use JDK 21 or newer for virtual threads. No Kafka installation or external dependencies are needed.

In one terminal, compile both programs and start the broker. It binds both ports on all interfaces, so run it on a trusted network.

```sh
javac -d out Broker.java Producer.java
java -cp out Broker
```

Wait for both listening messages. In a second terminal in the same directory, run each command separately.

```sh
java -cp out Producer localhost 9092
java -cp out Producer localhost 9093
```

| First connection | Listener | Address returned | Expected result on a typical laptop |
| --- | --- | --- | --- |
| `localhost:9092` | EXTERNAL | `localhost:9092` | `Discovered broker connected` |
| `localhost:9093` | INTERNAL | `broker:9093` | `UnknownHostException: broker` if the name is unknown |

The revealing line is `Discovered broker: broker:9093`. If you see it, the first connection worked and the client read the reply. The next connection depends on whether **the client** can resolve and reach `broker`. That name might work inside a container network and fail on the host.

Watch the broker terminal too. A successful run produces two connection logs, usually with different remote ports. A name lookup failure leaves just the first connection. Stop the broker with Ctrl+C.

## Change one variable

In `Broker.java`, change the INTERNAL advertised address from `broker:9093` to `localhost:9093`. Stop the broker, recompile, restart it and repeat the second command. Both connections should now succeed locally even though the listening port stayed the same.

## Run the same broker from two networks

Stop the local broker to free port 9092. If you tried the previous edit, restore
`broker:9093` in `Broker.java` before building. Start Docker and run this in
the project directory in the first terminal.

```sh
docker compose up --build broker
```

Wait for both listening messages. Leave the logs open and run the following
experiments from a second terminal in the project directory.

**1. Connect from the host.** Compose publishes port 9092 on the host's
loopback interface. Both connections go through that port.

```sh
javac -d out Producer.java
java -cp out Producer localhost 9092
```

**2. Connect from another container.** Compose DNS resolves the service name
`broker` on the shared network. Port 9093 stays inside that network.

```sh
docker compose run --rm producer
```

Look for `Discovered broker: localhost:9092` on the host and
`Discovered broker: broker:9093` in the container. Both runs should end with
`Discovered broker connected`.

**3. Switch only the container's bootstrap port.**

```sh
docker compose run --rm producer broker 9092
```

The first connection reaches the broker. The reply says `localhost:9092`,
so the producer tries to connect to **its own container**. Expect a connection
refused error and just one new EXTERNAL connection in the broker logs.

When finished, press Ctrl+C in the first terminal and run `docker compose down`.

## What goes over the wire?

The broker immediately sends a four-byte big-endian length followed by the UTF-8 bytes of the address. The producer accepts lengths from 1 to 1024 bytes, reads the full address and opens a fresh socket to it. It closes that socket as soon as it connects.

This is a small custom protocol. It models endpoint discovery only and omits Kafka metadata requests, partitions and record delivery.
