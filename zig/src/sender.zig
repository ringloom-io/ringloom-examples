// SPDX-License-Identifier: Apache-2.0
//! Discovers a target service through the broker and sends it fixed-size messages.
//!
//!   zig build sender                                 # ten 64-byte messages to "echo"
//!   zig build sender -- --count 500 --size 8192      # a burst larger than the receive ring
//!   zig build sender -- --retry-ms 5                 # retry a full ring for up to 5 ms per message
const std = @import("std");
const ringloom = @import("ringloom_service");
const cli = @import("cli.zig");

pub fn main(init: std.process.Init) !void {
    const io = init.io;
    const args = try cli.Args.parse(init);
    const storage = args.string("--storage", cli.storage_path);
    const target = args.string("--target", "echo");
    const node = try args.int(i16, "--node", 1);
    const count = try args.int(u64, "--count", 10);
    const size = try args.int(usize, "--size", 64);
    const retry: std.Io.Duration = .fromMilliseconds(try args.int(i64, "--retry-ms", 0));

    const engine = ringloom.RingLoomEngine.start(init.gpa, .{
        .storage_path = storage,
        .group = cli.group,
        .service_name = args.string("--service", "sender"),
        .broker_node_id = node,
    }) catch |err| return cli.startFailed(io, err, storage);
    defer engine.deinit();

    // tag::discover[]
    const client = try engine.createClient(target);
    waitForInstance(io, client, .fromSeconds(10)) catch |err| {
        cli.printErr(io, "no instance of \"{s}\" registered within 10 s: start the receiver first", .{target});
        return err;
    };
    // end::discover[]

    const payload = try init.gpa.alloc(u8, size);
    defer init.gpa.free(payload);
    @memset(payload, '.');

    var accepted: u64 = 0;
    var rejected: u64 = 0;
    for (0..count) |sequence| {
        std.mem.writeInt(u64, payload[0..8], sequence, .little);
        if (sendWithRetry(io, client, payload, retry)) {
            accepted += 1;
        } else |err| switch (err) {
            error.BufferFull, error.SendBufferFull, error.BackPressure, error.BackPressureTimeout => rejected += 1,
            else => return err,
        }
    }
    cli.print(io, "sender: target={s} attempted={d} accepted={d} rejected={d}", .{ target, count, accepted, rejected });
}

/// Wait until the broker has told this client about at least one instance of the target.
fn waitForInstance(io: std.Io, client: *ringloom.ServiceClient, timeout: std.Io.Duration) !void {
    const deadline = std.Io.Timestamp.now(io, .awake).addDuration(timeout);
    while (std.Io.Timestamp.now(io, .awake).compare(.lt, deadline)) {
        client.pollTransport();
        if (client.instanceCount() > 0) return;
        try std.Io.sleep(io, .fromMilliseconds(1), .awake);
    }
    return error.TargetUnavailable;
}

// tag::retry[]
/// `send` never blocks: a full receive ring fails immediately. The caller decides
/// how long a message may wait; after `budget` the failure is returned.
fn sendWithRetry(io: std.Io, client: *ringloom.ServiceClient, payload: []const u8, budget: std.Io.Duration) !void {
    const deadline = std.Io.Timestamp.now(io, .awake).addDuration(budget);
    while (true) {
        client.send(payload) catch |err| switch (err) {
            error.BufferFull, error.SendBufferFull, error.BackPressure, error.BackPressureTimeout => {
                if (std.Io.Timestamp.now(io, .awake).compare(.gte, deadline)) return err;
                std.atomic.spinLoopHint();
                continue;
            },
            else => return err,
        };
        return;
    }
}
// end::retry[]
