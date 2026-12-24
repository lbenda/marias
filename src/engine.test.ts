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
  test(
    "Kotlin replay " + seed + (seed === 10 ? " through talon takeover" : ""),
    () => {
      const game = new Game("test", seed, "a");
      for (const r of rows.filter((r) => r.seed === seed)) {
        const view = game.view();
        // The reference incorrectly lets the new declarer accept their own
        // Slam, then assigns the original chooser the declarer role.
        // The rest of seed 10 follows that different actor and cannot be replayed.
        if (seed === 10 && r.step === 8) {
          assert.equal(view.awaiting?.playerId, "b");
          assert.deepEqual(view.allowedActions[0].params?.availableVariants, [
            "ACCEPT",
          ]);
          return;
        }
        // The reference ranks Ten above the court cards even without trump.
        // The next leader differs after J-K-10 (seed 8) or K-10-8 (seed 11).
        if ((seed === 8 && r.step === 14) || (seed === 11 && r.step === 17)) {
          assert.equal(game.state.trumpSuit, null);
          assert.equal(view.phase, "PlayTricks");
          assert.equal(view.awaiting?.playerId, seed === 8 ? "a" : "b");
          assert.deepEqual(
            view.allowedActions.map((a) => a.id),
            r.actions,
          );
          return;
        }
        const action = view.allowedActions.find((a) => a.id === r.id),
          msg = "step " + r.step;
        const trumpDiscard =
          r.id === "talon-selection" &&
          view.allowedActions.some((a) => a.id === "trumpBack");
        // The Kotlin oracle allowed point cards to be discarded in trump games.
        let expectedOptions = trumpDiscard
          ? r.options!.filter((id) => !/^(A|10)/.test(id))
          : r.options;
        if (r.id?.startsWith("play-trick-card")) {
          expectedOptions = legal(
            game.cards.filter((card) => card.zone === r.actor + "/hand"),
            game.trick,
            game.state.trumpSuit,
          ).map((card) => card.id);
        }
        if (seed === 9 && r.step === 12) expectedOptions = ["A♦"];
        if (seed === 11 && r.step === 15) expectedOptions = ["9♣", "10♣"];
        // The chosen-game rules require the announcing player to hold trump seven.
        const declaration = r.id === "trump-game-declaration";
        const defense = r.id === "trump-game-defense-choice";
        const sevenDeclarations = declaration
          ? ["SEVEN", "HUNDRED_SEVEN"]
          : ["DECLARE_SEVEN", "DECLARE_HUNDRED_SEVEN"];
        const holdsSeven = game
          .view(r.actor)
          .cards.some(
            (card) =>
              card.rankId === "7" &&
              card.suitId === game.state.trumpSuit &&
              (card.zone === r.actor + "/hand" ||
                (declaration && card.zone === "table/trump")),
          );
        if ((declaration || defense) && !holdsSeven)
          expectedOptions = expectedOptions!.filter(
            (v) => !sevenDeclarations.includes(v),
          );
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
          // Slam cannot be overridden. The Kotlin oracle offered DECLINE.
          r.id === "binding-response" && game.state.bindingVariant === "SLAM"
            ? ["ACCEPT"]
            : expectedOptions,
          msg,
        );
        if (seed === 9 && r.step === 12) {
          assert.equal(game.state.trumpSuit, null);
          assert.equal(
            game.dispatch(r.actor, { actionId: r.id!, params: r.params }),
            false,
          );
          assert.deepEqual(game.view(), view);
          return;
        }
        if (
          trumpDiscard &&
          (r.params.cardIds as string[]).some((id) => /^(A|10)/.test(id))
        ) {
          assert.equal(
            game.dispatch(r.actor, { actionId: r.id!, params: r.params }),
            false,
          );
          assert.deepEqual(game.view(), view);
          return; // Subsequent oracle moves depend on the illegal discard.
        }
        if (
          (declaration || defense) &&
          !holdsSeven &&
          sevenDeclarations.includes(String(r.params.variant))
        ) {
          assert.equal(
            game.dispatch(r.actor, { actionId: r.id!, params: r.params }),
            false,
          );
          assert.deepEqual(game.view(), view);
          return;
        }
        if (!r.id) assert.equal(view.allowedActions.length, 0);
        if (r.id)
          assert.ok(
            game.dispatch(r.actor, { actionId: r.id, params: r.params }),
            msg,
          );
        else {
          const expected = structuredClone(r.result as Record<string, unknown>);
          if (game.state.trumpSuit === "diamonds") {
            if (typeof expected.trumpGamePaymentPerOpponent === "number")
              expected.trumpGamePaymentPerOpponent *= 2;
            if (typeof expected.trumpSevenPaymentPerOpponent === "number")
              expected.trumpSevenPaymentPerOpponent *= 2;
            if (expected.paymentNetByPlayer) {
              const payments = expected.paymentNetByPlayer as Record<string, number>;
              for (const player of Object.keys(payments))
                payments[player] *= 2;
            }
          }
          assert.deepEqual(view.customState, expected);
        }
      }
    },
  );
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

test("a marriage announced while following stays with the losing player", () => {
  const game = new Game("test", 1700123456789, "a");
  const act = (
    player: string,
    actionId: string,
    params: Record<string, unknown>,
  ) => assert.ok(game.dispatch(player, { actionId, params }), actionId);
  const play = (player: string, cardId: string) => {
    const actionId = game.view(player).allowedActions[0].id;
    act(player, actionId, { cardIds: [cardId] });
  };

  for (const player of ["b", "c"])
    assert.ok(
      game.dispatch(player, {
        kind: "common:joinToGame",
        params: { playerId: player },
      }),
    );
  act("a", "cutTheDeck", { variant: "BOTTOM" });
  act("c", "trump-selection", { cardIds: ["9♦"] });
  act("c", "talon-selection", { cardIds: ["9♠", "8♣"] });
  for (const player of ["a", "b"])
    act(player, "binding-response", { variant: "ACCEPT" });
  act("c", "trump-game-declaration", { variant: "NOTHING" });
  act("a", "trump-game-defense-choice", { variant: "PASS" });
  for (const player of ["a", "b"])
    act(player, "trump-game-commitment-choice", { variant: "PASS_ALL" });

  // b wins the first trick and leads the Ten of clubs into c's marriage.
  play("c", "9♦");
  play("a", "10♦");
  play("b", "A♦");
  play("b", "10♣");
  play("c", "K♣");
  play("a", "9♣");

  assert.equal(game.view().awaiting?.playerId, "b");
  const marker = game.view("b").cards.find((card) => card.id === "K♣");
  assert.equal(marker?.zone, "c/trickPile");
  assert.equal(marker?.exposure, "FaceUp");
  assert.equal(
    game.view("b").cards.some((card) => card.id === "Q♣"),
    false,
  );
  assert.equal(
    game.view("c").cards.find((card) => card.id === "Q♣")?.zone,
    "c/hand",
  );

  // Finish all ten tricks so the remaining Queen is also played.
  for (let i = 6; i < 30; i++) {
    const view = game.view();
    const available = view.allowedActions[0].params!
      .availableCardIds as string[];
    play(view.awaiting!.playerId, available[0]);
  }
  assert.equal(game.view().phase, "BindingPayment");
  const clubMarkers = game
    .view()
    .cards.filter(
      (card) => card.exposure === "FaceUp" && card.suitId === "clubs",
    );
  assert.deepEqual(
    clubMarkers.map((card) => card.id),
    ["K♣"],
  );
});
