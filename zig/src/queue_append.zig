// SPDX-License-Identifier: Apache-2.0
//! Appends one payload to an on-disk queue and prints its index.
//!
//!   zig build queue-append                           # appends to data/events
const std = @import("std");
const queue = @import("ringloom_queue");

pub fn main(init: std.process.Init) !void {
    // tag::append[]
    var events = try queue.Queue([]const u8).open(.{
        .dir = "data/events",
        .create = true,
        .roll_scheme = queue.roll.findSchemeByName("FAST_DAILY"),
        .allocator = init.gpa,
    }, queue.RawCodec);
    defer events.deinit();

    const index = try events.append("hello ringloom");
    // end::append[]

    var buffer: [128]u8 = undefined;
    var stdout = std.Io.File.stdout().writerStreaming(init.io, &buffer);
    try stdout.interface.print("queue-append: index={d}\n", .{index});
    try stdout.interface.flush();
}
