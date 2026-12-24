import { test } from "node:test";
import assert from "node:assert/strict";
import { Game } from "./engine.ts";
import type { EngineActionRequest } from "../ui/web/src/types.ts";

function setup() {
  const game = new Game("selection", 10, "a");
  function act(
    player: string,
    actionId: string,
    params: EngineActionRequest["params"],
  ) {
    assert.ok(game.dispatch(player, { actionId, params }), actionId);
  }
  function variant(player: string, actionId: string, value: string) {
    act(player, actionId, { variant: value });
  }
  function discard(player: string, cards: string[]) {
    act(player, "talon-selection", { cardIds: cards });
  }
  function options(player: string) {
    return game.view(player).allowedActions[0]?.params?.availableVariants;
  }
  function handSize(player: string) {
    return game
      .view(player)
      .cards.filter((card) => card.zone === player + "/hand").length;
  }
  for (const player of ["b", "c"])
    act(player, "joinPlayer-3", { playerId: player });
  variant("a", "cutTheDeck", "MIDDLE");
  act("c", "trump-selection", { cardIds: ["J♥"] });
  return { game, act, variant, discard, options, handSize };
}

for (const declarer of ["a", "b"]) {
  test(
    "trump takeover by " + declarer + " transfers declarer and first lead",
    () => {
      const { game, variant, discard, options, handSize } = setup();
      discard("c", ["K♦", "Q♣"]);
      assert.equal(
        game
          .view("c")
          .cards.filter((card) => card.zone === "table/talon" && card.id)
          .length,
        0,
      );
      if (declarer === "b") variant("a", "binding-response", "ACCEPT");
      variant(declarer, "binding-response", "DECLINE");
      assert.equal(handSize(declarer), 12);
      assert.equal(handSize("c"), 10);
      for (const viewer of ["a", "b", "c"]) {
        const transferred = game
          .view(viewer)
          .cards.filter(
            (card) =>
              card.zone === declarer + "/hand" &&
              ["K♦", "Q♣"].includes(card.id ?? ""),
          );
        assert.equal(transferred.length, viewer === declarer ? 2 : 0);
      }
      const before = game.view(declarer);
      assert.equal(
        game.dispatch(declarer, {
          actionId: "talon-selection",
          cardIds: ["K♦"],
        }),
        false,
      );
      assert.deepEqual(game.view(declarer), before);
      discard(declarer, ["K♦", "Q♣"]);
      assert.equal(handSize(declarer), 10);
      assert.deepEqual(options(declarer), ["SLAM", "MISERE"]);
      variant(declarer, "binding", "SLAM");
      const defenders = declarer === "a" ? ["b", "c"] : ["c", "a"];
      for (const defender of defenders) {
        assert.deepEqual(options(defender), ["ACCEPT"]);
        assert.equal(
          game.dispatch(defender, {
            actionId: "binding-response",
            variant: "DECLINE",
          }),
          false,
        );
        variant(defender, "binding-response", "ACCEPT");
      }
      assert.equal(
        game.view().players.find((p) => p.role === "DECLARER")?.id,
        declarer,
      );
      for (const defender of defenders) variant(defender, "doubling", "PASS");
      assert.equal(game.phase, "PlayTricks");
      assert.equal(game.actor, declarer);
      assert.equal(game.state.trumpSuit, null);
      assert.equal(game.view().cards.length, 32);
    },
  );
}

test("accepted Betl after takeover starts and completes ten tricks", () => {
  const { game, act, variant, discard, options, handSize } = setup();
  discard("c", ["K♦", "Q♣"]);
  variant("a", "binding-response", "DECLINE");
  discard("a", ["K♦", "Q♣"]);
  variant("a", "binding", "MISERE");
  for (const defender of ["b", "c"]) {
    assert.deepEqual(options(defender), ["ACCEPT", "DECLINE"]);
    variant(defender, "binding-response", "ACCEPT");
  }
  assert.equal(game.view().players.find((p) => p.role === "DECLARER")?.id, "a");
  variant("b", "doubling", "PASS");
  variant("c", "doubling", "PASS");
  assert.equal(game.actor, "a");
  for (let i = 0; i < 30; i++) {
    const view = game.view();
    const action = view.allowedActions[0];
    act(view.awaiting!.playerId, action.id, {
      cardIds: [(action.params!.availableCardIds as string[])[0]],
    });
  }
  assert.equal(game.phase, "Scoring");
  assert.equal(game.state.tricks, 10);
  for (const player of ["a", "b", "c"]) assert.equal(handSize(player), 0);
});

test("a Betl takeover can only be raised to Durch by a different player", () => {
  const { game, variant, discard, options, handSize } = setup();
  discard("c", ["K♦", "Q♣"]);
  variant("a", "binding-response", "DECLINE");
  discard("a", ["K♦", "Q♣"]);
  variant("a", "binding", "MISERE");
  variant("b", "binding-response", "DECLINE");
  discard("b", ["K♦", "Q♣"]);
  assert.deepEqual(options("b"), ["SLAM"]);
  const before = game.view("b");
  assert.equal(
    game.dispatch("b", { actionId: "binding", variant: "MISERE" }),
    false,
  );
  assert.equal(
    game.dispatch("b", { actionId: "binding", variant: "TRUMP_GAME" }),
    false,
  );
  assert.deepEqual(game.view("b"), before);
  variant("b", "binding", "SLAM");
  for (const defender of ["c", "a"]) {
    assert.deepEqual(options(defender), ["ACCEPT"]);
    variant(defender, "binding-response", "ACCEPT");
    assert.equal(handSize(defender), 10);
  }
  variant("c", "doubling", "PASS");
  variant("a", "doubling", "DOUBLE");
  variant("b", "doubling", "REDOUBLE");
  variant("c", "doubling", "PASS");
  variant("a", "doubling", "PASS");
  assert.equal(game.actor, "b");
  assert.equal(game.phase, "PlayTricks");
  assert.equal(game.state.doublingVariant, "REDOUBLE");
});

test("the chooser may declare Betl; the next player may raise to Durch", () => {
  const { game, act, variant, discard, options } = setup();
  act("c", "trumpBack", { cardIds: ["J♥"] });
  discard("c", ["J♥", "10♠"]);
  variant("c", "binding", "MISERE");
  variant("a", "binding-response", "DECLINE");
  discard("a", ["J♥", "10♠"]);
  assert.deepEqual(options("a"), ["SLAM"]);
  variant("a", "binding", "SLAM");
  variant("b", "binding-response", "ACCEPT");
  variant("c", "binding-response", "ACCEPT");
  assert.equal(game.view().players.find((p) => p.role === "DECLARER")?.id, "a");
});

test("trump talon excludes Aces and Tens and rejects them without changing state", () => {
  const { game, discard } = setup();
  const view = game.view("c");
  const offered = view.allowedActions.find((a) => a.id === "talon-selection")!;
  const version = game.version;
  assert.deepEqual(offered.params?.availableCardIds, [
    "K♦",
    "Q♣",
    "8♥",
    "J♣",
    "9♥",
  ]);
  for (const cardIds of [
    ["K♦", "A♥"],
    ["K♦", "10♠"],
    ["A♥", "10♠"],
  ]) {
    assert.equal(
      game.dispatch("c", { actionId: "talon-selection", cardIds }),
      false,
    );
    assert.deepEqual(game.view("c"), view);
    assert.equal(game.version, version);
  }
  discard("c", ["K♦", "Q♣"]);
  assert.equal(game.state.bindingVariant, "TRUMP_GAME");
  assert.equal(
    game.view("c").cards.filter((card) => card.zone === "table/talon").length,
    2,
  );
});

for (const variant of ["MISERE", "SLAM"]) {
  test(`${variant} permits discarding an Ace and Ten after returning the trump`, () => {
    const { game, act, discard } = setup();
    act("c", "trumpBack", { cardIds: ["J♥"] });
    const offered = game.view("c").allowedActions[0].params
      ?.availableCardIds as string[];
    assert.ok(offered.includes("A♥"));
    assert.ok(offered.includes("10♠"));
    discard("c", ["A♥", "10♠"]);
    act("c", "binding", { variant });
    assert.equal(game.state.bindingVariant, variant);
    if (variant === "MISERE") {
      act("a", "binding-response", { variant: "DECLINE" });
      discard("a", ["A♥", "10♠"]);
      act("a", "binding", { variant: "SLAM" });
      assert.equal(game.state.bindingVariant, "SLAM");
    }
  });
}

function prepareSevenDeclaration(seed: number, trump: string, cards: string[]) {
  const game = new Game("seven", seed, "a");
  for (const p of ["b", "c"])
    assert.ok(
      game.dispatch(p, { kind: "common:joinToGame", params: { playerId: p } }),
    );
  assert.ok(game.dispatch("a", { actionId: "cutTheDeck", variant: "TOP" }));
  assert.ok(
    game.dispatch("c", { actionId: "trump-selection", cardIds: [trump] }),
  );
  assert.ok(
    game.dispatch("c", { actionId: "talon-selection", cardIds: cards }),
  );
  for (const p of ["a", "b"])
    assert.ok(
      game.dispatch(p, { actionId: "binding-response", variant: "ACCEPT" }),
    );
  return game;
}

for (const declaration of ["NOTHING", "HUNDRED"]) {
  test(`discarded trump seven permits ${declaration} but no Seven announcement`, () => {
    const game = prepareSevenDeclaration(1, "10♠", ["7♠", "9♥"]);
    const before = game.view("c");
    const version = game.version;
    assert.deepEqual(before.allowedActions[0].params?.availableVariants, [
      "NOTHING",
      "HUNDRED",
    ]);
    for (const variant of ["SEVEN", "HUNDRED_SEVEN"])
      assert.equal(
        game.dispatch("c", { actionId: "trump-game-declaration", variant }),
        false,
      );
    assert.deepEqual(game.view("c"), before);
    assert.equal(game.version, version);
    assert.ok(
      game.dispatch("c", {
        actionId: "trump-game-declaration",
        variant: declaration,
      }),
    );
    const defense = game.view("a");
    const defenseVariants = defense.allowedActions[0].params
      ?.availableVariants as string[];
    assert.ok(!defenseVariants.includes("DECLARE_SEVEN"));
    assert.ok(!defenseVariants.includes("DECLARE_HUNDRED_SEVEN"));
    assert.equal(
      game.dispatch("a", {
        actionId: "trump-game-defense-choice",
        variant: "DECLARE_SEVEN",
      }),
      false,
    );
    assert.deepEqual(game.view("a"), defense);
    assert.ok(
      defense.cards
        .filter((card) => card.zone === "table/talon")
        .every((card) => card.id === null),
    );
  });
}

for (const [trump, declaration] of [
  ["10♠", "SEVEN"],
  ["7♠", "HUNDRED_SEVEN"],
]) {
  test(`holding trump seven permits ${declaration}, including when selected as trump`, () => {
    const game = prepareSevenDeclaration(1, trump, ["7♣", "9♥"]);
    assert.deepEqual(
      game.view("c").allowedActions[0].params?.availableVariants,
      ["NOTHING", "HUNDRED", "SEVEN", "HUNDRED_SEVEN"],
    );
    assert.ok(
      game.dispatch("c", {
        actionId: "trump-game-declaration",
        variant: declaration,
      }),
    );
    assert.equal(game.state.trumpSevenCalledBy, "c");
    assert.ok(
      (
        game.view("a").allowedActions[0].params?.availableVariants as string[]
      ).includes("DOUBLE_SEVEN"),
    );
  });
}

test("the defender holding trump seven can announce it against the declarer", () => {
  const game = prepareSevenDeclaration(4, "8♥", ["Q♥", "J♦"]);
  assert.deepEqual(game.view("c").allowedActions[0].params?.availableVariants, [
    "NOTHING",
    "HUNDRED",
  ]);
  assert.ok(
    game.dispatch("c", {
      actionId: "trump-game-declaration",
      variant: "NOTHING",
    }),
  );
  assert.deepEqual(game.view("a").allowedActions[0].params?.availableVariants, [
    "PASS",
    "DOUBLE_GAME",
    "DECLARE_HUNDRED",
    "DECLARE_SEVEN",
    "DECLARE_HUNDRED_SEVEN",
  ]);
  assert.deepEqual(game.view("b").allowedActions, []);
  assert.ok(
    game.dispatch("a", {
      actionId: "trump-game-defense-choice",
      variant: "DECLARE_HUNDRED_SEVEN",
    }),
  );
  assert.equal(game.state.trumpSevenCalledBy, "a");
});
