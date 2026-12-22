import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { Game } from "./engine.ts";
const rows = JSON.parse(
  readFileSync(new URL("./replay.json", import.meta.url), "utf8"),
) as {
  seed: number;
  step: number;
  actions: string[];
  actor: string;
  phase: string;
  id: string | null;
  params: Record<string, unknown>;
  options: string[] | null;
  result?: object;
}[];
for (const seed of new Set(rows.map((r) => r.seed))) {
  test("Kotlin replay " + seed, () => {
    const game = new Game("test", seed, "a");
    for (const r of rows.filter((r) => r.seed === seed)) {
      const view = game.view();
      const action = view.allowedActions.find((a) => a.id === r.id),
        msg = "step " + r.step;
      assert.deepEqual(
        view.allowedActions.map((a) => a.id),
        r.actions,
        msg,
      );
      assert.equal(view.phase, r.phase, msg);
      if (view.awaiting) assert.equal(view.awaiting.playerId, r.actor, msg);
      assert.equal(action?.id ?? null, r.id, msg);
      assert.deepEqual(
        action?.params?.availableVariants ??
          action?.params?.availableCardIds ??
          null,
        r.options,
        msg,
      );
      if (!r.id) assert.equal(view.allowedActions.length, 0);
      if (r.id)
        assert.ok(
          game.dispatch(r.actor, { actionId: r.id, params: r.params }),
          msg,
        );
      else assert.deepEqual(view.customState, r.result);
    }
  });
}
test("reject invalid actor, repeated and hidden cards without mutation", () => {
  const g = new Game("test", 42, "a");
  for (const p of ["b", "c"])
    assert.ok(
      g.dispatch(p, { kind: "common:joinToGame", params: { playerId: p } }),
    );
  assert.ok(
    g.dispatch("a", { actionId: "cutTheDeck", params: { variant: "TOP" } }),
  );
  const before = g.view("c");
  assert.equal(
    g.view("a").cards.filter((k) => k.zone === "c/hand" && k.id).length,
    0,
  );
  const cards = before.cards.filter((k) => k.id);
  assert.equal(cards.length, 7);
  assert.ok(
    !g.dispatch("a", { actionId: "trump-selection", cardIds: [cards[0].id!] }),
  );
  assert.ok(
    !g.dispatch("c", { actionId: "trump-selection", cardIds: ["missing"] }),
  );
  assert.deepEqual(g.view("c"), before);
  assert.ok(
    g.dispatch("c", { actionId: "trump-selection", cardIds: [cards[0].id!] }),
  );
  assert.ok(
    !g.dispatch("c", {
      actionId: "talon-selection",
      cardIds: [cards[1].id!, cards[1].id!],
    }),
  );
});
import { Contract } from "./contract.ts";
import { deck, legal } from "./deck.ts";
test("highest doubling cannot be raised again", () => {
  const c = new Contract();
  c.round("a", "DEFENSE", ["MAIN", "SEVEN"]);
  c.doublingVariant = "RESURGE";
  assert.deepEqual(c.options(), ["PASS_ALL", "DOUBLE_SEVEN"]);
  assert.throws(() => c.choose("DOUBLE_BOTH", ["a", "b", "c"]));
  assert.equal(c.doublingVariant, "RESURGE");
});
test("all higher trumps are offered when void, and leading is unrestricted", () => {
  const cards = deck(1);
  const pick = (ids: string[]) =>
    ids.map((id) => cards.find((c) => c.id === id)!);
  const hand = pick(["A♠", "9♣", "7♠", "K♠"]);
  const table = pick(["Q♦", "J♠"]);
  assert.deepEqual(legal(hand, [], null), hand);
  assert.deepEqual(legal(hand, table, "spades"), pick(["K♠", "A♠"]));
  assert.deepEqual(legal(hand, table, null), hand);
});
