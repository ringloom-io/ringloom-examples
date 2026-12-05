// SPDX-License-Identifier: Apache-2.0
const std = @import("std");

pub fn build(b: *std.Build) void {
    const target = b.standardTargetOptions(.{});
    const optimize = b.standardOptimizeOption(.{});

    // Both packages are pinned release tarballs in build.zig.zon.
    const ringloom = b.dependency("ringloom", .{ .target = target, .optimize = optimize });
    const queue = b.dependency("ringloom_queue", .{ .target = target, .optimize = optimize });

    const imports: []const std.Build.Module.Import = &.{
        .{ .name = "ringloom_service", .module = ringloom.module("ringloom_service") },
        .{ .name = "ringloom_common", .module = ringloom.module("ringloom_common") },
        .{ .name = "ringloom_queue", .module = queue.module("ringloom_queue") },
    };

    // The broker comes from the same RingLoom release as the service library.
    const broker = ringloom.artifact("ringloom-broker");
    b.installArtifact(broker);
    const brokers = [_]struct { step: []const u8, config: []const u8, help: []const u8 }{
        .{ .step = "broker", .config = "config/local.properties", .help = "Run a single broker with topics enabled" },
        .{ .step = "broker-node-1", .config = "config/node-1.properties", .help = "Run broker node 1 of a two-node group" },
        .{ .step = "broker-node-2", .config = "config/node-2.properties", .help = "Run broker node 2 of a two-node group" },
    };
    for (brokers) |entry| {
        const run = runFromProjectRoot(b, b.addRunArtifact(broker));
        run.addArgs(&.{ "--config", entry.config });
        b.step(entry.step, entry.help).dependOn(&run.step);
    }

    const samples = [_]struct { name: []const u8, source: []const u8, help: []const u8 }{
        .{ .name = "receiver", .source = "src/receiver.zig", .help = "Register a service and count received messages" },
        .{ .name = "sender", .source = "src/sender.zig", .help = "Send messages to a discovered service" },
        .{ .name = "topic-publisher", .source = "src/topic_publisher.zig", .help = "Publish to a persistent topic and wait for acknowledgement" },
        .{ .name = "queue-append", .source = "src/queue_append.zig", .help = "Append to an on-disk queue" },
        .{ .name = "queue-replay", .source = "src/queue_replay.zig", .help = "Read one queue with independent tailers, then replay it" },
    };

    const verify = b.addExecutable(.{
        .name = "verify",
        .root_module = b.createModule(.{ .root_source_file = b.path("src/verify.zig"), .target = target, .optimize = optimize }),
    });
    const run_verify = runFromProjectRoot(b, b.addRunArtifact(verify));
    run_verify.has_side_effects = true;
    run_verify.addArtifactArg(broker);

    for (samples) |sample| {
        const exe = b.addExecutable(.{
            .name = sample.name,
            .root_module = b.createModule(.{
                .root_source_file = b.path(sample.source),
                .target = target,
                .optimize = optimize,
                .imports = imports,
            }),
        });
        b.installArtifact(exe);
        const run = runFromProjectRoot(b, b.addRunArtifact(exe));
        run.addPassthruArgs();
        b.step(sample.name, sample.help).dependOn(&run.step);
        run_verify.addArtifactArg(exe);
    }

    run_verify.addPassthruArgs();
    b.step("verify", "Run every sample against fresh brokers and check the results").dependOn(&run_verify.step);
}

/// Queue samples write to data/ relative to this directory, so every process starts here.
fn runFromProjectRoot(b: *std.Build, run: *std.Build.Step.Run) *std.Build.Step.Run {
    run.setCwd(b.path("."));
    run.stdio = .inherit;
    return run;
}
