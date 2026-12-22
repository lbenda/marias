export type Card = {
  id: string;
  suit: string;
  rank: string;
  zone: string;
  visible: string | null;
  idx: number;
};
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
const strength = (c: Card) =>
  ["7", "8", "9", "J", "Q", "K", "10", "A"].indexOf(c.rank);
export function legal(hand: Card[], table: Card[], trump: string | null) {
  if (!table.length) return hand;
  for (const suit of [table[0].suit, trump]) {
    const same = hand
      .filter((c) => c.suit === suit)
      .sort((a, b) => strength(a) - strength(b));
    if (!same.length) continue;
    const highest = Math.max(
      ...table.filter((c) => c.suit === suit).map(strength),
    );
    const higher = same.filter((c) => strength(c) > highest);
    return higher.length ? higher : same;
  }
  return hand;
}
export function winningIndex(table: Card[], trump: string | null) {
  const value = (c: Card) =>
    (c.suit === trump ? 20 : c.suit === table[0].suit ? 10 : 0) + strength(c);
  return table.map(value).indexOf(Math.max(...table.map(value)));
}
