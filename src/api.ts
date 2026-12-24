import Fastify from "fastify";
import websocket from "@fastify/websocket";
import cors from "@fastify/cors";
import { randomUUID } from "node:crypto";
import { EventEmitter } from "node:events";
import { Game, rules } from "./engine.ts";
import type {
  EngineCreateGameRequest,
  EngineActionRequest,
} from "../ui/web/src/types.ts";

type Params = { id: string; player: string };
const path = "/engine/games",
  playerPath = path + "/:id/players/:player";
export async function buildServer() {
  const app = Fastify();
  const games = new Map<string, Game>();
  const changes = new EventEmitter();
  await app.register(cors, {
    origin: ["http://localhost:5173", "http://127.0.0.1:5173"],
    exposedHeaders: ["ETag"],
    methods: ["GET", "POST", "DELETE"],
  });
  await app.register(websocket);
  app.get("/health", () => ({ status: "ok" }));
  app.post<{ Body: EngineCreateGameRequest }>(path, (req, res) => {
    const body = req.body;
    if (
      body?.ruleSetId !== rules ||
      !Array.isArray(body.players) ||
      !body.players[0]?.id
    )
      return res.code(400).send({ error: "Invalid ruleset or players" });
    try {
      const g = new Game(
        randomUUID(),
        body.gameSeed ?? Date.now(),
        body.players[0].id,
      );
      games.set(g.id, g);
      return res.code(201).send(g.view(body.viewPlayerId));
    } catch {
      return res.code(400).send({ error: "Invalid game" });
    }
  });
  const missing = { error: "Game not found" };
  app.get<{ Params: Params }>(playerPath, (req, res) => {
    const g = games.get(req.params.id);
    return g ? g.view(req.params.player) : res.code(404).send(missing);
  });
  app.post<{ Params: Params; Body: EngineActionRequest }>(
    playerPath + "/actions",
    (req, res) => {
      const { id, player } = req.params,
        g = games.get(id);
      if (!g) return res.code(404).send(missing);
      if (!g.dispatch(player, req.body))
        return res
          .code(400)
          .send({ error: g.rejectionMessage(player, req.body) });
      changes.emit(id);
      return g.view(player);
    },
  );
  app.get<{ Params: Params }>(playerPath + "/events", async (req, res) => {
    const { id, player } = req.params,
      g = games.get(id);
    if (!g) return res.code(404).send(missing);
    const tag = req.headers["if-none-match"]?.match(/^"?v?(\d+)"?$/);
    const wait = Math.min(
      60,
      Number(String(req.headers.prefer).match(/wait=(\d+)/)?.[1] ?? 0),
    );
    const unchanged = () => tag && Number(tag[1]) >= g.version;
    if (unchanged() && wait)
      await new Promise<void>((resolve) => {
        function finish() {
          clearTimeout(timer);
          changes.off(id, finish);
          res.raw.off("close", finish);
          resolve();
        }
        const timer = setTimeout(finish, wait * 1000);
        changes.once(id, finish);
        res.raw.once("close", finish);
      });
    if (!games.has(id)) return res.code(404).send(missing);
    res.header("Cache-Control", "no-store").header("ETag", "v" + g.version);
    return unchanged() ? res.code(304).send() : g.view(player);
  });
  app.get<{ Params: Params }>(
    playerPath + "/ws",
    { websocket: true },
    (socket, req) => {
      const { id, player } = req.params;
      function push() {
        if (socket.readyState !== 1) return;
        const g = games.get(id);
        if (!g) {
          socket.send(
            JSON.stringify({ type: "error", message: missing.error }),
          );
          socket.close(1008);
          return;
        }
        socket.send(
          JSON.stringify({
            type: "state",
            version: g.version,
            data: g.view(player),
          }),
        );
      }
      changes.on(id, push);
      socket.once("close", () => changes.off(id, push));
      push();
    },
  );
  app.delete<{ Params: { id: string } }>(path + "/:id", (req, res) => {
    if (!games.delete(req.params.id)) return res.code(404).send(missing);
    changes.emit(req.params.id);
    changes.removeAllListeners(req.params.id);
    return res.code(204).send();
  });
  return app;
}
