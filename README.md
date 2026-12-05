# RingLoom examples

Small, runnable programs for the RingLoom project family. Each one is explained on
[ringloom.dev](https://ringloom.dev/docs/examples/); this repository is the source the
guides quote.

| Directory | Build | Uses |
|---|---|---|
| [`zig/`](zig/) | `zig build` | RingLoom 0.5.0 and RingLoom Queue 0.2.2 release tarballs |
| [`java/`](java/) | Gradle | RingLoom Framework for Java 0.1.0 from Maven Central, RingLoom 0.5.0 broker |

Requirements: Linux x86_64. Zig 0.17.1 for `zig/`, JDK 25 for `java/`. The first build
downloads dependencies.

## Zig samples

```sh
cd zig
zig build broker                        # terminal 1: a local broker
zig build receiver                      # terminal 2: service "echo"
zig build sender                        # terminal 3: ten messages to "echo"
```

| Guide | Commands |
|---|---|
| Local messages | `broker`, `receiver`, `sender` |
| Two broker nodes | `broker-node-1`, `broker-node-2`, `receiver -- --node 2`, `sender` |
| Backpressure | `broker`, `receiver -- --delay-ms 100`, `sender -- --count 500 --size 8192 [--retry-ms 5]` |
| Persistent topics | `broker`, `topic-publisher` |
| Queue replay | `queue-replay`, `queue-append` (no broker) |

`zig build --help` lists every step. Runtime state lives in `/tmp/ringloom-examples`;
delete it when no broker is running.

## Java quickstart

```sh
cd java
./gradlew ringloomBroker                # terminal 1: downloads and runs the matching broker
./gradlew :quickstart:receiver:run      # terminal 2: the "greeter" service
./gradlew :quickstart:sender:run        # terminal 3: sends ten greetings
```

## Verification

`zig build verify` and `./gradlew check` run every sample against fresh brokers and
check their output. CI runs both on every change and weekly.

## License

Apache License 2.0. See [LICENSE](LICENSE).
