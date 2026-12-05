# RingLoom examples

Runnable samples for the RingLoom project family. The website (ringloom-site) shows
these files verbatim, so every change here is a documentation change.

## Rules

- Samples consume **released** artifacts only: `ringloom` and `ringloom-queue` release
  tarballs in `zig/build.zig.zon`; Maven Central coordinates and the matching broker
  release in `java/`. Never point a sample at a sibling checkout or a snapshot.
- Upgrade versions as one set: `zig/build.zig.zon` (use `zig fetch --save=NAME URL`),
  `java/gradle/libs.versions.toml`, and `ringloom.broker.sha256` in
  `java/gradle.properties` (SHA-256 of the broker tarball from the GitHub release).
  The Java broker version must match the bindings the framework depends on.
- Readers see only Zig, Java, Gradle and `zig build` commands. Keep verification logic in
  `zig/src/verify.zig` and `java/verification/`, never in the samples.
- Mark regions the website quotes with `// tag::NAME[]` and `// end::NAME[]` lines.
  Renaming or removing a region breaks the site build; grep ringloom-site for
  `region="NAME"` first.
- Every behaviour a guide claims must be asserted by `zig build verify` or
  `./gradlew check`. Record what was asserted, not more.

## Commands

- Zig (0.17.1, Linux x86_64): `cd zig && zig build verify` (all) or
  `zig build verify -- local-ipc` (one scenario).
- Java (JDK 25, Linux x86_64): `cd java && ./gradlew check`.
- Both use the fixed loopback ports 19101/19102: stop hand-started brokers first.
- The broker requires absolute paths. Samples use `/tmp/ringloom-examples`; the
  verifiers copy configs into a fresh workspace and rewrite only that prefix.
