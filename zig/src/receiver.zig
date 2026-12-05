// SPDX-License-Identifier: Apache-2.0
//! Registers a named service with a broker and counts the messages it receives.
//!
//!   zig build receiver                               # service "echo" on node 1, until Ctrl+C
//!   zig build receiver -- --count 10                 # exit after ten messages
//!   zig build receiver -- --node 2                   # register with broker node 2
//!   zig build receiver -- --delay-ms 100             # simulate a slow consumer
const std = @import("std");
const ringloom = @import("ringloom_service");
const cli = @import("cli.zig");

var io_for_handler: std.Io = undefined;
var handler_delay: std.Io.Duration = .fromMilliseconds(0);
var received = std.atomic.Value(u64).init(0);

// tag::handler[]
/// Runs on the engine's consumer thread for every message addressed to this service.
fn onMessage(template_id: i32, payload: []const u8) void {
    _ = template_id;
    // `payload` points into the receive ring and is only valid during this call.
    // Copy it if you need it later.
    _ = payload;
    if (handler_delay.nanoseconds > 0) std.Io.sleep(io_for_handler, handler_delay, .awake) catch {};
    _ = received.fetchAdd(1, .release);
}
// end::handler[]

pub fn main(init: std.process.Init) !void {
    const io = init.io;
    const args = try cli.Args.parse(init);
    const storage = args.string("--storage", cli.storage_path);
    const service = args.string("--service", "echo");
    const node = try args.int(i16, "--node", 1);
    const expected = try args.int(u64, "--count", 0); // 0: run until stopped
    const timeout_ms = try args.int(i64, "--timeout-ms", 0); // 0: no deadline
    io_for_handler = io;
    handler_delay = .fromMilliseconds(try args.int(i64, "--delay-ms", 0));
    cli.stopOnSignals();

    // tag::register[]
    const engine = ringloom.RingLoomEngine.start(init.gpa, .{
        .storage_path = storage,
        .group = cli.group,
        .service_name = service,
        .broker_node_id = node,
    }) catch |err| return cli.startFailed(io, err, storage);
    defer engine.deinit();
    engine.setMessageHandler(&onMessage);
    // end::register[]
    cli.print(io, "receiver ready: service={s} node={d}", .{ service, node });

    const started = std.Io.Timestamp.now(io, .awake);
    while (!cli.stop_requested.load(.acquire)) {
        if (expected > 0 and received.load(.acquire) >= expected) break;
        if (timeout_ms > 0 and started.durationTo(std.Io.Timestamp.now(io, .awake)).toMilliseconds() > timeout_ms) break;
        try std.Io.sleep(io, .fromMilliseconds(20), .awake);
    }
    engine.stop();

    const total = received.load(.acquire);
    cli.print(io, "receiver: service={s} received={d}", .{ service, total });
    if (expected > 0 and total < expected) return error.MissingMessages;
}
