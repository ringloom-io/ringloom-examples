// SPDX-License-Identifier: Apache-2.0
//! `zig build verify [-- SCENARIO...]` runs each sample as a reader would, against
//! fresh brokers, and checks what it printed. Each scenario gets its own workspace
//! under .ringloom/verify/ with its own copy of config/*.properties; it is removed
//! after a pass and kept for inspection after a failure. The copies keep the fixed
//! ports, so stop any broker you started by hand first.
const std = @import("std");

const Bins = struct {
    broker: []const u8,
    receiver: []const u8,
    sender: []const u8,
    topic_publisher: []const u8,
    queue_append: []const u8,
    queue_replay: []const u8,
};

const Scenario = struct {
    name: []const u8,
    run: *const fn (*Workspace) anyerror!void,
};

const scenarios = [_]Scenario{
    .{ .name = "local-ipc", .run = localIpc },
    .{ .name = "remote-routing", .run = remoteRouting },
    .{ .name = "backpressure", .run = backpressure },
    .{ .name = "persistent-topics", .run = persistentTopics },
    .{ .name = "queue-replay", .run = queueReplay },
    .{ .name = "queue-append", .run = queueAppend },
};

pub fn main(init: std.process.Init) !void {
    const io = init.io;
    const arena = init.arena.allocator();
    const args = try init.minimal.args.toSlice(arena);
    if (args.len < 7) return error.ExpectedSampleBinaries;
    const cwd = std.Io.Dir.cwd();
    const bins: Bins = .{
        .broker = try cwd.realPathFileAlloc(io, args[1], arena),
        .receiver = try cwd.realPathFileAlloc(io, args[2], arena),
        .sender = try cwd.realPathFileAlloc(io, args[3], arena),
        .topic_publisher = try cwd.realPathFileAlloc(io, args[4], arena),
        .queue_append = try cwd.realPathFileAlloc(io, args[5], arena),
        .queue_replay = try cwd.realPathFileAlloc(io, args[6], arena),
    };
    const config_dir = try cwd.realPathFileAlloc(io, "config", arena);
    const selected = args[7..];

    var failures: usize = 0;
    var ran: usize = 0;
    for (scenarios) |scenario| {
        if (selected.len > 0 and !contains(selected, scenario.name)) continue;
        ran += 1;
        var workspace = try Workspace.init(io, arena, bins, config_dir, scenario.name);
        scenario.run(&workspace) catch |err| {
            workspace.stopAll();
            failures += 1;
            std.debug.print("FAIL {s}: {s}; logs kept in {s}\n", .{ scenario.name, @errorName(err), workspace.path });
            continue;
        };
        workspace.stopAll();
        try cwd.deleteTree(io, workspace.path);
    }
    if (ran == 0) return error.UnknownScenario;
    if (failures > 0) return error.VerificationFailed;
}

fn localIpc(w: *Workspace) !void {
    _ = try w.start("broker", &.{ w.bins.broker, "--config", try w.config("local.properties") });
    try w.waitForFile("storage/examples/services/broker_1.dat");
    const receiver = try w.start("receiver", &.{ w.bins.receiver, "--storage", w.storage, "--count", "10", "--timeout-ms", "20000" });
    try w.expectExit("sender", &.{ w.bins.sender, "--storage", w.storage, "--storage", w.storage });
    try w.waitExit(receiver, "receiver");
    try w.expectLog("sender", "attempted=10 accepted=10 rejected=0");
    try w.expectLog("receiver", "received=10");
    w.pass("local-ipc: sent=10 failed=0 received=10", .{});
}

fn remoteRouting(w: *Workspace) !void {
    _ = try w.start("broker-1", &.{ w.bins.broker, "--config", try w.config("node-1.properties") });
    _ = try w.start("broker-2", &.{ w.bins.broker, "--config", try w.config("node-2.properties") });
    try w.waitForFile("storage/examples/services/broker_1.dat");
    try w.waitForFile("storage/examples/services/broker_2.dat");
    const receiver = try w.start("receiver", &.{ w.bins.receiver, "--storage", w.storage, "--node", "2", "--count", "10", "--timeout-ms", "20000" });
    try w.expectExit("sender", &.{ w.bins.sender, "--storage", w.storage, "--node", "1" });
    try w.waitExit(receiver, "receiver");
    try w.expectLog("sender", "attempted=10 accepted=10 rejected=0");
    try w.expectLog("receiver", "received=10");
    w.pass("remote-routing: nodes=2 sent=10 failed=0 received=10", .{});
}

fn backpressure(w: *Workspace) !void {
    const broker = try w.start("broker", &.{ w.bins.broker, "--config", try w.config("local.properties") });
    try w.waitForFile("storage/examples/services/broker_1.dat");
    const receiver = try w.start("receiver", &.{ w.bins.receiver, "--storage", w.storage, "--delay-ms", "100" });
    try w.expectExit("sender", &.{ w.bins.sender, "--storage", w.storage, "--count", "500", "--size", "8192" });
    const accepted = try w.logNumber("sender", "accepted=");
    const rejected = try w.logNumber("sender", "rejected=");
    if (accepted == 0 or rejected == 0 or accepted + rejected != 500) return error.ExpectedAcceptedAndRejected;
    // Both processes must still be running and stop cleanly when asked.
    try w.stop(receiver, "receiver");
    try w.expectLog("receiver", "received=");
    try w.stop(broker, "broker");
    w.pass("backpressure: attempted=500 accepted={d} rejected={d} broker-alive=true consumer-alive=true", .{ accepted, rejected });
}

fn persistentTopics(w: *Workspace) !void {
    _ = try w.start("broker", &.{ w.bins.broker, "--config", try w.config("local.properties") });
    try w.waitForFile("storage/examples/services/broker_1.dat");
    try w.expectExit("topic-publisher", &.{ w.bins.topic_publisher, "--storage", w.storage });
    try w.expectLog("topic-publisher", "published=10");
    if (try w.logNumber("topic-publisher", "acked-through=") == 0) return error.MissingAck;
    w.pass("persistent-topics: published=10 single-node-append-ack=true", .{});
}

fn queueReplay(w: *Workspace) !void {
    try w.expectExit("queue-replay", &.{w.bins.queue_replay});
    try w.expectLog("queue-replay", "appended=3 tailer-a=3 tailer-b=3 reopened=3 ordered=true");
    w.pass("queue-replay: appended=3 tailer-a=3 tailer-b=3 reopened=3 ordered=true", .{});
}

fn queueAppend(w: *Workspace) !void {
    try w.expectExit("queue-append", &.{w.bins.queue_append});
    try w.expectLog("queue-append", "index=");
    w.pass("queue-append: appended=1", .{});
}

const Workspace = struct {
    io: std.Io,
    arena: std.mem.Allocator,
    bins: Bins,
    config_dir: []const u8,
    path: []const u8,
    storage: []const u8,
    running: std.ArrayList(Running) = .empty,

    const Running = struct { name: []const u8, child: *std.process.Child };

    fn init(io: std.Io, arena: std.mem.Allocator, bins: Bins, config_dir: []const u8, name: []const u8) !Workspace {
        const path = try std.fmt.allocPrint(arena, ".ringloom/verify/{s}", .{name});
        const cwd = std.Io.Dir.cwd();
        try cwd.deleteTree(io, path);
        try cwd.createDirPath(io, path);
        const absolute = try cwd.realPathFileAlloc(io, path, arena);
        return .{
            .io = io,
            .arena = arena,
            .bins = bins,
            .config_dir = config_dir,
            .path = absolute,
            .storage = try std.fmt.allocPrint(arena, "{s}/storage", .{absolute}),
        };
    }

    /// Copies a sample config into the workspace, moving /tmp/ringloom-examples there.
    fn config(w: *Workspace, name: []const u8) ![]const u8 {
        const cwd = std.Io.Dir.cwd();
        const source = try std.fs.path.join(w.arena, &.{ w.config_dir, name });
        const text = try cwd.readFileAlloc(w.io, source, w.arena, .limited(1 << 16));
        const rewritten = try std.mem.replaceOwned(u8, w.arena, text, "/tmp/ringloom-examples", w.path);
        const target = try std.fs.path.join(w.arena, &.{ w.path, name });
        try cwd.writeFile(w.io, .{ .sub_path = target, .data = rewritten });
        return target;
    }

    fn logPath(w: *Workspace, name: []const u8) ![]const u8 {
        return std.fmt.allocPrint(w.arena, "{s}/{s}.log", .{ w.path, name });
    }

    /// Starts a process in the workspace with stdout and stderr in NAME.log.
    fn start(w: *Workspace, name: []const u8, argv: []const []const u8) !*std.process.Child {
        const log = try std.Io.Dir.cwd().createFile(w.io, try w.logPath(name), .{});
        defer log.close(w.io);
        const child = try w.arena.create(std.process.Child);
        child.* = try std.process.spawn(w.io, .{
            .argv = argv,
            .cwd = .{ .path = w.path },
            .stdin = .ignore,
            .stdout = .{ .file = log },
            .stderr = .{ .file = log },
        });
        try w.running.append(w.arena, .{ .name = name, .child = child });
        return child;
    }

    /// Runs a process to completion; it must exit with status 0.
    fn expectExit(w: *Workspace, name: []const u8, argv: []const []const u8) !void {
        const child = try w.start(name, argv);
        try w.waitExit(child, name);
    }

    fn waitExit(w: *Workspace, child: *std.process.Child, name: []const u8) !void {
        const term = try child.wait(w.io);
        if (!term.success()) {
            std.debug.print("  {s}: {f}\n", .{ name, term });
            return error.ProcessFailed;
        }
    }

    /// Sends SIGTERM to a process that must still be running and must exit cleanly.
    fn stop(w: *Workspace, child: *std.process.Child, name: []const u8) !void {
        std.posix.kill(child.id.?, .TERM) catch return error.ProcessNotRunning;
        try w.waitExit(child, name);
    }

    fn stopAll(w: *Workspace) void {
        var index = w.running.items.len;
        while (index > 0) {
            index -= 1;
            const child = w.running.items[index].child;
            if (child.id) |pid| {
                std.posix.kill(pid, .TERM) catch {};
                _ = child.wait(w.io) catch {};
            }
        }
        w.running.clearRetainingCapacity();
    }

    fn waitForFile(w: *Workspace, relative: []const u8) !void {
        const path = try std.fs.path.join(w.arena, &.{ w.path, relative });
        var attempts: usize = 0;
        while (attempts < 400) : (attempts += 1) {
            if (std.Io.Dir.cwd().access(w.io, path, .{})) |_| return else |_| {}
            try std.Io.sleep(w.io, .fromMilliseconds(50), .awake);
        }
        return error.BrokerNotReady;
    }

    fn readLog(w: *Workspace, name: []const u8) ![]const u8 {
        return std.Io.Dir.cwd().readFileAlloc(w.io, try w.logPath(name), w.arena, .limited(1 << 20));
    }

    fn expectLog(w: *Workspace, name: []const u8, needle: []const u8) !void {
        if (std.mem.indexOf(u8, try w.readLog(name), needle) == null) {
            std.debug.print("  {s}.log does not contain \"{s}\"\n", .{ name, needle });
            return error.UnexpectedOutput;
        }
    }

    fn logNumber(w: *Workspace, name: []const u8, key: []const u8) !u64 {
        const text = try w.readLog(name);
        const at = std.mem.lastIndexOf(u8, text, key) orelse return error.UnexpectedOutput;
        var end = at + key.len;
        while (end < text.len and std.ascii.isDigit(text[end])) end += 1;
        return std.fmt.parseInt(u64, text[at + key.len .. end], 10);
    }

    fn pass(w: *Workspace, comptime format: []const u8, values: anytype) void {
        _ = w;
        std.debug.print("PASS " ++ format ++ "\n", values);
    }
};

fn contains(list: []const [:0]const u8, name: []const u8) bool {
    for (list) |item| if (std.mem.eql(u8, item, name)) return true;
    return false;
}
