import { test } from "node:test";
import assert from "node:assert/strict";
import { buildServer } from "./api.ts";
import { rules } from "./engine.ts";
import { once } from "node:events";
import WebSocket from "ws";
import type { EngineActionRequest } from "../ui/web/src/types.ts";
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

test("HTTP explains a rejected Seven declaration without revealing the talon", async (t) => {
  const app = await buildServer();
  t.after(() => app.close());
  const created = await app.inject({
    method: "POST",
    url: "/engine/games",
    payload: { ruleSetId: rules, players: [{ id: "a" }], gameSeed: 1 },
  });
  assert.equal(created.statusCode, 201);
  const path = "/engine/games/" + created.json().id + "/players/";
  const dispatch = (p: string, payload: EngineActionRequest) =>
    app.inject({ method: "POST", url: path + p + "/actions", payload });
  for (const p of ["b", "c"])
    assert.equal(
      (
        await dispatch(p, {
          kind: "common:joinToGame",
          params: { playerId: p },
        })
      ).statusCode,
      200,
    );
  assert.equal(
    (await dispatch("a", { actionId: "cutTheDeck", variant: "TOP" }))
      .statusCode,
    200,
  );
  assert.equal(
    (await dispatch("c", { actionId: "trump-selection", cardIds: ["10♠"] }))
      .statusCode,
    200,
  );
  assert.equal(
    (
      await dispatch("c", {
        actionId: "talon-selection",
        cardIds: ["7♠", "9♥"],
      })
    ).statusCode,
    200,
  );
  for (const p of ["a", "b"])
    assert.equal(
      (await dispatch(p, { actionId: "binding-response", variant: "ACCEPT" }))
        .statusCode,
      200,
    );
  const before = (await app.inject(path + "c")).json();
  const selection = { actionId: "trump-game-declaration", variant: "SEVEN" };
  const wrongPlayer = await dispatch("a", selection);
  assert.equal(wrongPlayer.statusCode, 400);
  assert.deepEqual(wrongPlayer.json(), { error: "Invalid action request" });
  const rejected = await dispatch("c", selection);
  assert.equal(rejected.statusCode, 400);
  assert.deepEqual(rejected.json(), {
    error: "Cannot announce Seven without holding the trump seven",
  });
  assert.deepEqual((await app.inject(path + "c")).json(), before);
  assert.equal(
    (await dispatch("c", { actionId: selection.actionId, variant: "NOTHING" }))
      .statusCode,
    200,
  );
  const defense = await dispatch("a", {
    kind: "mariash:trumpGameDefenseChoice",
    params: { variant: "DECLARE_SEVEN" },
  });
  assert.equal(defense.statusCode, 400);
  assert.deepEqual(defense.json(), rejected.json());
});
