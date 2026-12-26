// Only for the live demo. A desktop app needs a screen, so every visitor gets a
// private virtual one (Xvnc) with two windows of the normal app, shown in the browser by noVNC.

import { spawn } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import { connect } from "node:net";
import { tmpdir } from "node:os";
import { extname, join, normalize } from "node:path";
import { WebSocketServer } from "ws";

const SCREEN_SIZE = "960x680";
const JAVA_ARGS = ["-Dprism.order=sw", "-Xmx96m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1",
  "--module-path", "/demo/app", "--module", "chat/chat.Main"];

// Both sides of the chat, and where their windows go. The window titles start with these names.
const SERVER = { side: "server", x: 26, y: 24 };
const CLIENT = { side: "client", x: 492, y: 24 };

const MAX_VISITORS = 3;
const KEEP_AFTER_LEAVING = 60_000;

const TYPES = { ".html": "text/html", ".css": "text/css", ".js": "text/javascript" };
const FOLDERS = { "/novnc/": "node_modules/@novnc/novnc/", "/": "public/" };

const sessions = new Map();
const freeDisplays = [1, 2, 3, 4];

// ----- The two apps of one visitor -----

function startSession() {
  const display = freeDisplays.shift();
  const folder = mkdtempSync(join(tmpdir(), "demo-"));

  const port = 5900 + display;
  const screen = spawn("Xvnc", [`:${display}`, "-geometry", SCREEN_SIZE, "-depth", "24", "-rfbport", port,
    "-localhost", "-SecurityTypes", "None", "-AcceptSetDesktopSize=0"], { stdio: "ignore" });
  const session = { display, folder, port, screen, apps: {}, connections: 0 };

  waitForPort(port).then(() => {
    session.windows = spawn("jwm", ["-f", "/demo/web/jwm.xml"], appOptions(session));

    // The client can only join once the server is there.
    startApp(session, SERVER).once("exit", () => !session.stopped && startApp(session, CLIENT));
  });

  return session;
}

function startApp(session, app) {
  // Every visitor's chat gets its own port, so visitors never see each other's messages.
  const args = [`--open=${app.side}`, `--port=${5000 + session.display}`];
  const program = spawn("java", [...JAVA_ARGS, ...args], appOptions(session));
  session.apps[app.side] = program;

  // Closing the window ends the app, so open it again.
  program.once("exit", () => {
    if (!session.stopped) setTimeout(startApp, 1000, session, app);
  });

  // Waits for the window and puts it in its place.
  return spawn("xdotool", ["search", "--sync", "--onlyvisible", "--name", `^Chat: ${app.side}`, "windowmove", app.x, app.y],
    appOptions(session));
}

function appOptions(session) {
  return {
    cwd: session.folder,
    env: { PATH: process.env.PATH, HOME: session.folder, LANG: "C.UTF-8", DISPLAY: `:${session.display}` },
    stdio: ["ignore", "ignore", "inherit"],
  };
}

function stopSession(id) {
  const session = sessions.get(id);
  sessions.delete(id);
  session.stopped = true;
  Object.values(session.apps).forEach((app) => app.kill("SIGKILL"));
  session.windows?.kill();
  session.screen.once("exit", () => {
    rmSync(session.folder, { recursive: true, force: true });
    freeDisplays.push(session.display);
  });
  session.screen.kill();
}

async function waitForPort(port) {
  for (let i = 0; i < 100; i++) {
    const open = await new Promise((resolve) => {
      const socket = connect(port, "127.0.0.1");
      socket.once("connect", () => { socket.destroy(); resolve(true); });
      socket.once("error", () => resolve(false));
    });
    if (open) return;
    await new Promise((resolve) => setTimeout(resolve, 50));
  }
}

// ----- The web page -----

const server = createServer(async (request, response) => {
  const path = normalize(new URL(request.url, "http://localhost").pathname);
  const prefix = path.startsWith("/novnc/") ? "/novnc/" : "/";
  const file = path === "/" ? "index.html" : path.slice(prefix.length);

  try {
    const content = await readFile(join(import.meta.dirname, FOLDERS[prefix], file));
    response.writeHead(200, { "Content-Type": TYPES[extname(file)] ?? "application/octet-stream" });
    response.end(content);
  } catch {
    response.writeHead(404).end("Not found");
  }
});

// Passes everything between the browser and the visitor's screen.
new WebSocketServer({ server, path: "/screen" }).on("connection", async (browser, request) => {
  const query = new URL(request.url, "http://localhost").searchParams;
  const id = query.get("visitor");

  // The app to go on with is running on another server.
  if (query.has("renew") && !sessions.has(id)) {
    browser.close(4004, "not here");
    return;
  }

  if (!id || (!sessions.has(id) && sessions.size >= MAX_VISITORS)) {
    browser.close(4000, "busy");
    return;
  }

  if (!sessions.has(id)) sessions.set(id, startSession());

  const session = sessions.get(id);
  clearTimeout(session.timeout);
  session.connections++;

  // The visitor may leave while the screen is still starting.
  browser.on("close", () => {
    session.connections--;
    if (session.connections === 0) session.timeout = setTimeout(() => stopSession(id), KEEP_AFTER_LEAVING);
  });

  await waitForPort(session.port);
  if (browser.readyState !== browser.OPEN) return;

  const screen = connect(session.port, "127.0.0.1");
  screen.on("data", (data) => browser.send(data));
  screen.on("close", () => browser.close());
  screen.on("error", () => browser.close());
  browser.on("message", (data) => screen.write(data));
  browser.on("close", () => screen.destroy());
});

server.listen(process.env.PORT ?? 80);
process.on("SIGTERM", () => process.exit());
