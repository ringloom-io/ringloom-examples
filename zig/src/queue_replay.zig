// SPDX-License-Identifier: Apache-2.0
//! Two independent tailers read the same queue, then a reopened queue replays it.
//!
//!   zig build queue-replay                           # uses a fresh data/replay directory
const std = @import("std");
const rq = @import("ringloom_queue");
const events = [_][]const u8{ "order-created", "risk-checked", "order-accepted" };

fn open(dir: []const u8, create: bool) !rq.Queue([]const u8) {
    return rq.Queue([]const u8).open(.{
        .dir = dir,
        .create = create,
        .enable_prefetcher = false,
        .enable_cleaner = false,
        .spawn_helper_threads = false,
    }, rq.RawCodec);
}

fn readExpected(tailer: anytype, expected: []const u8) !void {
    const entry = (try tailer.poll()) orelse return error.MissingMessage;
    // entry.message borrows mapped storage; compare it before the next poll.
    if (!std.mem.eql(u8, entry.message, expected)) return error.UnexpectedPayload;
}

pub fn main(init: std.process.Init) !void {
    const args = try init.minimal.args.toSlice(init.arena.allocator());
    const dir: []const u8 = if (args.len > 1) args[1] else "data/replay";
    // Start from an empty directory so the expected counts hold on every run.
    try std.Io.Dir.cwd().deleteTree(init.io, dir);
    // tag::tailers[]
    {
        var queue = try open(dir, true);
        defer queue.deinit();
        for (events) |event| _ = try queue.append(event);
        var a = try queue.tailer(0);
        defer a.deinit();
        var b = try queue.tailer(0);
        defer b.deinit();
        for (events) |event| try readExpected(&a, event);
        // A consumed every message; B still starts at the first one.
        for (events) |event| try readExpected(&b, event);
        if (try a.poll() != null or try b.poll() != null) return error.UnexpectedExtraMessage;
    }
    // end::tailers[]
    // tag::reopen[]
    {
        var reopened = try open(dir, false);
        defer reopened.deinit();
        var replay = try reopened.tailer(0);
        defer replay.deinit();
        for (events) |event| try readExpected(&replay, event);
        if (try replay.poll() != null) return error.UnexpectedExtraMessage;
    }
    // end::reopen[]
    var buffer: [128]u8 = undefined;
    var stdout = std.Io.File.stdout().writerStreaming(init.io, &buffer);
    try stdout.interface.print("queue-replay: appended=3 tailer-a=3 tailer-b=3 reopened=3 ordered=true\n", .{});
    try stdout.interface.flush();
}
