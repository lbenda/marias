import { test } from "node:test";
import assert from "node:assert/strict";
import { buildServer } from "./api.ts";
import { rules } from "./engine.ts";
import { once } from "node:events";
import WebSocket from "ws";
test(
  "HTTP, long poll, WebSocket and deletion",
  { timeout: 10000 },
  async (t) => {
    const app = await buildServer();
    const url = await app.listen({ host: "127.0.0.1", port: 0 });
    const create = await app.inject({
      method: "POST",
      url: "/engine/games",
      payload: { ruleSetId: rules, players: [{ id: "a" }], gameSeed: 1 },
    });
    assert.equal(create.statusCode, 201);
    const path = "/engine/games/" + create.json().id;
    const player = path + "/players/a";
    const ws = new WebSocket(url.replace("http", "ws") + player + "/ws");
    t.after(async () => {
      ws.terminate();
      await app.close();
    });
    assert.equal(JSON.parse(String((await once(ws, "message"))[0])).version, 1);
    const first = await app.inject(player + "/events");
    assert.equal(first.headers.etag, "v1");
    const headers = { "if-none-match": "v1" };
    assert.equal(
      (await app.inject({ url: player + "/events", headers })).statusCode,
      304,
    );
    const changed = once(ws, "message");
    const poll = app
      .inject({
        url: player + "/events",
        headers: { ...headers, prefer: "wait=3" },
      })
      .then((r) => r);
    const join = (p: string) =>
      app.inject({
        method: "POST",
        url: path + "/players/" + p + "/actions",
        payload: { kind: "common:joinToGame", params: { playerId: p } },
      });
    assert.equal((await join("b")).statusCode, 200);
    assert.equal(JSON.parse(String((await changed)[0])).version, 2);
    assert.equal((await poll).headers.etag, "v2");
    assert.equal((await join("b")).statusCode, 400);
    assert.equal((await join("c")).statusCode, 200);
    assert.equal(
      (await app.inject(player)).json().allowedActions[0].id,
      "cutTheDeck",
    );
    assert.equal(
      (await app.inject({ method: "DELETE", url: path })).statusCode,
      204,
    );
    assert.equal((await app.inject(player)).statusCode, 404);
  },
);
