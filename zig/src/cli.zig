// SPDX-License-Identifier: Apache-2.0
//! Shared defaults and a tiny `--name value` argument reader for the samples.
const std = @import("std");

/// Must match `broker.storage.path` and `broker.group.name` in config/*.properties.
/// Override the storage path with `--storage DIR` when a broker uses another one.
pub const storage_path = "/tmp/ringloom-examples/storage";
pub const group = "examples";

pub const Args = struct {
    items: []const [:0]const u8,

    pub fn parse(init: std.process.Init) !Args {
        return .{ .items = try init.minimal.args.toSlice(init.arena.allocator()) };
    }

    pub fn string(self: Args, name: []const u8, default: []const u8) []const u8 {
        for (self.items, 0..) |item, i| {
            if (std.mem.eql(u8, item, name) and i + 1 < self.items.len) return self.items[i + 1];
        }
        return default;
    }

    pub fn int(self: Args, comptime T: type, name: []const u8, default: T) !T {
        const text = self.string(name, "");
        return if (text.len == 0) default else std.fmt.parseInt(T, text, 10);
    }
};

/// Stops a sample loop on Ctrl+C or SIGTERM so the service unregisters cleanly.
pub var stop_requested = std.atomic.Value(bool).init(false);

pub fn stopOnSignals() void {
    const action: std.posix.Sigaction = .{
        .handler = .{ .handler = onSignal },
        .mask = std.posix.sigemptyset(),
        .flags = 0,
    };
    std.posix.sigaction(std.posix.SIG.INT, &action, null);
    std.posix.sigaction(std.posix.SIG.TERM, &action, null);
}

fn onSignal(_: std.posix.SIG) callconv(.c) void {
    stop_requested.store(true, .release);
}

/// Explains the most common start failure, then returns the original error.
pub fn startFailed(io: std.Io, err: anyerror, storage: []const u8) anyerror {
    if (err == error.FileNotFound) {
        printErr(io, "no broker metadata under {s}/{s}: start a broker first (zig build broker)", .{ storage, group });
    }
    return err;
}

pub fn printErr(io: std.Io, comptime format: []const u8, values: anytype) void {
    var buffer: [512]u8 = undefined;
    var writer = std.Io.File.stderr().writerStreaming(io, &buffer);
    writer.interface.print(format ++ "\n", values) catch {};
    writer.interface.flush() catch {};
}

pub fn print(io: std.Io, comptime format: []const u8, values: anytype) void {
    var buffer: [512]u8 = undefined;
    var writer = std.Io.File.stdout().writerStreaming(io, &buffer);
    writer.interface.print(format ++ "\n", values) catch {};
    writer.interface.flush() catch {};
}
