// SPDX-License-Identifier: Apache-2.0
//! Publishes to a persistent topic and waits until the broker acknowledges the append.
//!
//!   zig build topic-publisher                        # ten messages to "orders.events"
//!   zig build topic-publisher -- --count 100
//!
//! Requires `broker.topics.enabled=true` (config/local.properties).
const std = @import("std");
const ringloom = @import("ringloom_service");
const common = @import("ringloom_common");
const cli = @import("cli.zig");

pub fn main(init: std.process.Init) !void {
    const io = init.io;
    const args = try cli.Args.parse(init);
    const storage = args.string("--storage", cli.storage_path);
    const topic = args.string("--topic", "orders.events");
    const count = try args.int(u64, "--count", 10);

    // tag::register[]
    // Topic publishers drive the control agent themselves (`.manual`): registration
    // responses and acknowledgements are read by the `poll` calls in this thread.
    const engine = ringloom.RingLoomEngine.startWithOptions(init.gpa, .{
        .storage_path = storage,
        .group = cli.group,
        .service_name = "topic-publisher",
    }, .{ .control_agent_mode = .manual }) catch |err| return cli.startFailed(io, err, storage);
    defer engine.deinit();

    const config = common.topics.TopicConfig.fromName("FAST_DAILY", 0, false);
    var publisher = try engine.registerTopicPublication(config, topic);
    try engine.topic_publishers.register(&publisher);
    defer engine.topic_publishers.unregister(&publisher);
    // end::register[]

    var payload: [32]u8 = undefined;
    for (0..count) |sequence| {
        const text = try std.fmt.bufPrint(&payload, "event-{d}", .{sequence});
        try publish(io, engine, &publisher, text, @intCast(sequence));
    }

    // tag::ack[]
    // Tokens are acknowledged in order: once the last one is acked, every
    // earlier message has been appended to the topic leader's log.
    const last = publisher.lastAssignedToken();
    const deadline = std.Io.Timestamp.now(io, .awake).addDuration(.fromSeconds(10));
    while (!publisher.isAcked(last)) {
        if (std.Io.Timestamp.now(io, .awake).compare(.gte, deadline)) return error.AckTimeout;
        _ = engine.control_agent.poll(64);
        std.atomic.spinLoopHint();
    }
    // end::ack[]
    cli.print(io, "topic-publisher: topic={s} published={d} acked-through={d}", .{ topic, count, publisher.ackedSeq() });
}

// tag::publish[]
/// `publish` is non-blocking. While the leader publication is connecting or
/// back-pressured, let the Aeron client make progress and try again.
fn publish(
    io: std.Io,
    engine: *ringloom.RingLoomEngine,
    publisher: *ringloom.topics.TopicPublisher,
    payload: []const u8,
    correlation_id: i64,
) !void {
    const deadline = std.Io.Timestamp.now(io, .awake).addDuration(.fromSeconds(1));
    while (true) {
        switch (publisher.publish(payload, correlation_id, .replicate_once)) {
            .ok => return,
            .back_pressured, .not_connected => {
                if (std.Io.Timestamp.now(io, .awake).compare(.gte, deadline)) return error.PublishTimeout;
                _ = engine.aeron_runtime.doWork() catch {};
                std.atomic.spinLoopHint();
            },
            .not_registered, .failed => return error.PublishFailed,
        }
    }
}
// end::publish[]
