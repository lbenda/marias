import { test } from "node:test";
import assert from "node:assert/strict";
import {
  deck,
  isRedSuit,
  legal,
  suitColor,
  trumpMultiplier,
  winningIndex,
} from "./deck.ts";

const cards = deck(1);
const pick = (...ids: string[]) =>
  ids.map((id) => cards.find((c) => c.id === id)!);

test("Ten ranks below the Jack in no-trump games and above the King in trump games", () => {
  const hand = pick("9♣", "10♣", "J♣", "K♣", "A♠");
  const table = pick("Q♣");
  assert.deepEqual(legal(hand, table, null), pick("K♣"));
  assert.deepEqual(legal(hand, table, "hearts"), pick("K♣", "10♣"));
  assert.deepEqual(
    legal(pick("9♣", "10♣", "J♣"), pick("8♣"), null),
    pick("9♣", "10♣", "J♣"),
  );
  assert.equal(winningIndex(pick("10♣", "J♣", "A♠"), null), 1);
  assert.equal(winningIndex(pick("10♣", "J♣", "A♠"), "hearts"), 0);
  assert.equal(winningIndex(pick("10♣", "K♣", "A♣"), null), 2);
});

test("all led-suit cards remain legal after the trick has been trumped", () => {
  const hand = pick("7♣", "K♣", "A♣", "9♥");
  const table = pick("9♣", "10♥");
  assert.deepEqual(
    legal(hand, table, "hearts"),
    pick("7♣", "K♣", "A♣"),
  );
});

test("suits expose stable black and red color metadata", () => {
  assert.equal(suitColor("spades"), "BLACK");
  assert.equal(suitColor("clubs"), "BLACK");
  assert.equal(suitColor("diamonds"), "RED");
  assert.equal(suitColor("hearts"), "RED");
  assert.equal(isRedSuit("hearts"), true);
  assert.equal(isRedSuit("diamonds"), true);
  assert.equal(isRedSuit("spades"), false);
  assert.equal(isRedSuit("clubs"), false);
  assert.equal(isRedSuit("unknown"), false);
});

test("red trumps double rates while black and no-trump games do not", () => {
  assert.equal(trumpMultiplier("spades"), 1);
  assert.equal(trumpMultiplier("clubs"), 1);
  assert.equal(trumpMultiplier("hearts"), 2);
  assert.equal(trumpMultiplier("diamonds"), 2);
  assert.equal(trumpMultiplier(null), 1);
});
