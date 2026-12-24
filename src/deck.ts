export type Card = {
  id: string;
  suit: string;
  rank: string;
  zone: string;
  visible: string | null;
  idx: number;
};
export type SuitColor = "BLACK" | "RED";
export const SUIT_COLORS: Readonly<Record<string, SuitColor>> = {
  spades: "BLACK",
  clubs: "BLACK",
  diamonds: "RED",
  hearts: "RED",
};
export function suitColor(suit: string): SuitColor {
  return SUIT_COLORS[suit] ?? "BLACK";
}
export function isRedSuit(suit: string): boolean {
  return suitColor(suit) === "RED";
}
export function trumpMultiplier(suit: string | null): 1 | 2 {
  return suit && isRedSuit(suit) ? 2 : 1;
}
export const cuts = {
  TOP: 3,
  UNDER_TOP: 7,
  OVER_MIDDLE: 11,
  MIDDLE: 14,
  UNDER_MIDDLE: 17,
  OVER_BOTTOM: 21,
  BOTTOM: 25,
};
// Kotlin Random(Long): XorWow, including warmup and rejection sampling.
function random(seed: number) {
  let x = seed | 0,
    y = Math.floor(seed / 4294967296) | 0,
    z = 0,
    w = 0,
    v = ~x,
    d = (x << 10) ^ (y >>> 4);
  function next() {
    let t = x ^ (x >>> 2);
    x = y;
    y = z;
    z = w;
    w = v;
    v = t ^ (t << 1) ^ v ^ (v << 4);
    d = (d + 362437) | 0;
    return (v + d) | 0;
  }
  for (let i = 0; i < 64; i++) next();
  return (n: number) => {
    if (!(n & (n - 1))) return next() >>> (32 - Math.log2(n));
    for (;;) {
      const u = next() >>> 1,
        r = u % n;
      if (u - r + n - 1 < 2147483648) return r;
    }
  };
}
export function deck(seed: number) {
  const cards: Card[] = ["spades", "clubs", "diamonds", "hearts"].flatMap(
    (suit, i) =>
      ["7", "8", "9", "10", "J", "Q", "K", "A"].map((rank) => ({
        id: rank + "♠♣♦♥"[i],
        suit,
        rank,
        zone: "table/deck",
        visible: null,
        idx: 0,
      })),
  );
  const pick = random(seed);
  for (let i = 31; i > 0; i--) {
    const j = pick(i + 1);
    [cards[i], cards[j]] = [cards[j], cards[i]];
  }
  cards.forEach((c, i) => (c.idx = i + 1));
  return cards;
}
export function deal(
  cards: Card[],
  seed: number,
  variant: string,
  players: string[],
) {
  const n = cuts[variant as keyof typeof cuts] + random(seed)(6) - 1;
  const sorted = cards.slice(n).concat(cards.slice(0, n));
  sorted.forEach((c, i) => {
    const p =
      players[
        i < 7 ? 2 : i < 12 ? 0 : i < 17 ? 1 : i < 22 ? 2 : i < 27 ? 0 : 1
      ];
    c.zone = p + "/hand";
    c.visible = i >= 17 && i < 22 ? null : p;
    c.idx = i + 1;
  });
  return sorted;
}
function strength(c: Card, trump: string | null) {
  const ranks =
    trump === null
      ? ["7", "8", "9", "10", "J", "Q", "K", "A"]
      : ["7", "8", "9", "J", "Q", "K", "10", "A"];
  return ranks.indexOf(c.rank);
}
export function legal(hand: Card[], table: Card[], trump: string | null) {
  if (!table.length) return hand;
  const ledSuit = table[0].suit;
  const led = hand
    .filter((c) => c.suit === ledSuit)
    .sort((a, b) => strength(a, trump) - strength(b, trump));
  if (led.length) {
    const alreadyTrumped =
      trump !== null && table.some((c) => c.suit === trump);
    if (alreadyTrumped) return led;
    const highest = Math.max(
      ...table
        .filter((c) => c.suit === ledSuit)
        .map((c) => strength(c, trump)),
    );
    const higher = led.filter((c) => strength(c, trump) > highest);
    return higher.length ? higher : led;
  }
  if (trump !== null) {
    const trumps = hand
      .filter((c) => c.suit === trump)
      .sort((a, b) => strength(a, trump) - strength(b, trump));
    if (trumps.length) {
      const highestTrump = Math.max(
        ...table
          .filter((c) => c.suit === trump)
          .map((c) => strength(c, trump)),
      );
      const higher = trumps.filter(
        (c) => strength(c, trump) > highestTrump,
      );
      return higher.length ? higher : trumps;
    }
  }
  return hand;
}
export function winningIndex(table: Card[], trump: string | null) {
  const value = (c: Card) =>
    (c.suit === trump ? 20 : c.suit === table[0].suit ? 10 : 0) +
    strength(c, trump);
  return table.map(value).indexOf(Math.max(...table.map(value)));
}
