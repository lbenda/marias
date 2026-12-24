import type {
  EngineActionDto,
  EngineActionRequest,
  EngineGameResponse,
  EngineZoneDto,
} from "../ui/web/src/types.ts";
import { Contract, levels } from "./contract.ts";
import {
  deck,
  deal,
  cuts,
  legal,
  winningIndex,
  trumpMultiplier,
  type Card,
} from "./deck.ts";
export const rules = "marias:three-player:v1";
const trump = "table/trump",
  talon = "table/talon";
function zones(players: string[]) {
  const result: EngineZoneDto[] = [];
  function add(
    path: string,
    capacity: number,
    parent: string | null = "table",
    kind = "LIST",
  ) {
    result.push({ path, capacity, parent, kind, slots: null });
  }
  add("table/deck", 32, "table", "STACK");
  add(trump, 1);
  add("table", 3, null);
  add(talon, 2);
  for (const p of players) {
    add(p + "/hand", 12, p);
    add(p + "/trickPile", 30, p);
    add("table/" + p, 1);
  }
  return result;
}
function valid(p: string) {
  return (
    typeof p === "string" &&
    p.trim() &&
    p.length <= 100 &&
    !/[\/\x00-\x1f]/.test(p) &&
    ![
      "*",
      "table",
      "deck",
      "trump",
      "talon",
      "NOBODY",
      "__proto__",
      "constructor",
      "prototype",
    ].includes(p)
  );
}
export class Game {
  phase = "WaitForPlayerToJoin";
  players: string[] = [];
  roles = ["CUTTER", "DEALER", "CHOOSER"];
  cards: Card[] = [];
  actor: string | null = null;
  actions: EngineActionDto[] = [];
  version = 1;
  state = new Contract();
  trick: Card[] = [];
  private declarerIndex = 2;
  private gameTypeOptions = ["SLAM", "MISERE"];
  private talonTakers = new Set<string>();
  constructor(
    public id: string,
    public gameSeed: number,
    creator: string,
  ) {
    if (!valid(creator) || !Number.isSafeInteger(gameSeed))
      throw Error("Invalid creator or seed");
    this.join(creator);
  }
  private join(player: string) {
    this.players.push(player);
    if (this.players.length === 3) {
      this.cards = deck(this.gameSeed);
      this.phase = "PrepareTurn";
      this.offer(
        this.players[0],
        "cutTheDeck",
        "common:shuffleDeck",
        Object.keys(cuts),
      );
    } else
      this.actions = [2, 3]
        .filter((i) => i > this.players.length)
        .map((i) => ({
          id: "joinPlayer-" + i,
          kind: "common:joinToGame",
          interaction: "ExecuteOnly",
          params: { playerId: null },
        }));
  }
  private inZone(zone: string) {
    return this.cards.filter((c) => c.zone === zone);
  }
  private hand(p: string) {
    return this.inZone(p + "/hand");
  }
  private holdsTrumpSeven(p: string) {
    return this.cards.some(
      (card) =>
        card.rank === "7" &&
        card.suit === this.state.trumpSuit &&
        (card.zone === p + "/hand" ||
          (p === this.declarer && card.zone === trump)),
    );
  }
  private move(card: Card, zone: string, visible: string | null) {
    card.idx = 1 + Math.max(0, ...this.inZone(zone).map((c) => c.idx));
    card.zone = zone;
    card.visible = visible;
  }
  private reindex() {
    this.cards = [...new Set(this.cards.map((c) => c.zone))].flatMap((z) =>
      this.inZone(z)
        .sort((a, b) => a.idx - b.idx)
        .map((c, i) => {
          c.idx = i + 1;
          return c;
        }),
    );
  }
  private offer(
    p: string,
    id: string,
    kind: string,
    availableVariants: string[],
  ) {
    this.actor = p;
    this.actions = [
      {
        id,
        kind,
        interaction: "ChooseVariant",
        params: {
          availableVariants,
          variant: null,
          ...(id === "cutTheDeck" ? { zone: "table/deck" } : {}),
        },
      },
    ];
  }
  private pick(
    p: string,
    id: string,
    kind: string,
    toZone: string,
    options: Card[],
    count = 1,
  ) {
    this.actor = p;
    this.actions = [
      {
        id,
        kind,
        interaction: "ChooseCards",
        params: {
          toZone,
          availableCardIds: options.map((c) => c.id),
          cardIds: [],
          minCount: count,
          maxCount: count,
        },
      },
    ];
  }
  private chooseTalon(p: string) {
    const t = this.inZone(trump);
    const options = this.hand(p).filter(
      (card) => !t.length || (card.rank !== "A" && card.rank !== "10"),
    );
    this.pick(
      p,
      "talon-selection",
      "mariash:talonSelection",
      talon,
      options,
      2,
    );
    if (t.length) {
      const action = this.actions[0];
      this.pick(p, "trumpBack", "common:drawCard", p + "/hand", t);
      this.actions.push(action);
    }
  }
  view(viewer?: string): EngineGameResponse {
    return {
      id: this.id,
      ruleSetId: rules,
      gameSeed: this.gameSeed,
      phase: this.phase,
      players: this.players.map((id, i) => ({ id, role: this.roles[i] })),
      zones: this.cards.length ? zones(this.players) : [],
      cards: this.cards.map((c) => {
        const open = c.visible === "*",
          show = open || (!!viewer && c.visible === viewer);
        return {
          id: show ? c.id : null,
          index: c.idx,
          zone: c.zone,
          slot: null,
          exposure: open ? "FaceUp" : c.visible ? "RevealedTo" : "FaceDown",
          revealedTo: show && !open && c.visible ? [c.visible] : null,
          deckTypeId: "FRENCH",
          backSuitId: "RED",
          suitId: show ? c.suit : null,
          rankId: show ? c.rank : null,
        };
      }),
      awaiting: this.actor
        ? {
            playerId: this.actor,
            prompt: this.actions.at(-1)!.kind,
            details: null,
          }
        : null,
      pendingActions: [],
      allowedActions:
        viewer === undefined || viewer === this.actor
          ? structuredClone(this.actions)
          : [],
      customState: structuredClone({ ...this.state }),
    };
  }
  private requestedAction(req: EngineActionRequest) {
    return this.actions.find((a) =>
      req?.actionId != null ? a.id === req.actionId : a.kind === req?.kind,
    );
  }
  rejectionMessage(p: string, req: EngineActionRequest) {
    const action = this.requestedAction(req);
    const variant = req?.params?.variant ?? req?.variant;
    if (
      this.actor === p &&
      ((action?.id === "trump-game-declaration" &&
        (variant === "SEVEN" || variant === "HUNDRED_SEVEN")) ||
        (action?.id === "trump-game-defense-choice" &&
          (variant === "DECLARE_SEVEN" ||
            variant === "DECLARE_HUNDRED_SEVEN"))) &&
      !this.holdsTrumpSeven(p)
    )
      return "Cannot announce Seven without holding the trump seven";
    return "Invalid action request";
  }
  dispatch(p: string, req: EngineActionRequest) {
    const action = this.requestedAction(req);
    if (!action || !valid(p) || (this.actor !== null && p !== this.actor))
      return false;
    const s = this.state,
      [a, b, c] = this.players;
    const v = req.params?.variant ?? req.variant;
    const ids = req.params?.cardIds ?? req.cardIds;
    const options = action.params!;
    if (
      action.interaction === "ChooseVariant" &&
      (typeof v !== "string" ||
        !(options.availableVariants as string[]).includes(v))
    )
      return false;
    if (
      action.interaction === "ChooseCards" &&
      (!Array.isArray(ids) ||
        ids.length !== options.minCount ||
        new Set(ids).size !== ids.length ||
        ids.some((id) => !(options.availableCardIds as string[]).includes(id)))
    )
      return false;
    const picked = this.cards.filter(
      (card) => Array.isArray(ids) && ids.includes(card.id),
    );
    const variant = String(v);
    switch (action.kind) {
      case "common:joinToGame":
        if (this.players.includes(p) || req.params?.playerId !== p)
          return false;
        this.join(p);
        break;
      case "common:shuffleDeck":
        this.roles[0] = "DEFENSE";
        this.cards = deal(this.cards, this.gameSeed, variant, this.players);
        this.reindex();
        this.pick(
          c,
          "trump-selection",
          "mariash:trumpSelection",
          trump,
          this.hand(c).filter((card) => card.visible === c),
        );
        break;
      case "mariash:trumpSelection":
        for (const card of this.hand(p)) card.visible = p;
        picked[0].zone = trump;
        this.reindex();
        this.phase = "Binding";
        this.chooseTalon(p);
        break;
      case "common:drawCard":
        this.move(picked[0], p + "/hand", p);
        this.chooseTalon(p);
        break;
      case "mariash:talonSelection":
        for (const card of picked) {
          card.zone = talon;
          card.visible = null;
        }
        this.reindex();
        if (this.inZone(trump).length) this.bind(p, "TRUMP_GAME");
        else this.offer(p, "binding", "mariash:binding", this.gameTypeOptions);
        break;
      case "mariash:binding":
        this.bind(p, variant);
        break;
      case "mariash:bindingResponse":
        if (variant === "DECLINE") {
          for (const card of this.inZone(trump))
            this.move(card, c + "/hand", c);
          for (const card of this.inZone(talon))
            this.move(card, p + "/hand", p);
          this.talonTakers.add(p);
          this.gameTypeOptions =
            s.bindingVariant === "MISERE" ? ["SLAM"] : ["SLAM", "MISERE"];
          s.bindingVariant = null;
          this.chooseTalon(p);
        } else if (this.nextPlayer(p) !== this.declarer)
          this.offerBindingResponse(this.nextPlayer(p));
        else {
          this.roles = this.players.map((player) =>
            player === this.declarer ? "DECLARER" : "DEFENSE",
          );
          s.trumpSuit = this.inZone(trump)[0]?.suit ?? null;
          if (s.trumpSuit)
            this.offer(
              this.declarer,
              "trump-game-declaration",
              "mariash:trumpGameDeclaration",
              this.holdsTrumpSeven(this.declarer)
                ? ["NOTHING", "HUNDRED", "SEVEN", "HUNDRED_SEVEN"]
                : ["NOTHING", "HUNDRED"],
            );
          else
            this.offer(
              this.nextPlayer(this.declarer),
              "doubling",
              "mariash:doubling",
              ["PASS", "DOUBLE"],
            );
        }
        break;
      case "mariash:trumpGameDeclaration":
        this.inZone(trump)[0].visible = "*";
        s.trumpGameDeclaration = variant;
        s.declare(p, variant, "DECLARER");
        this.offer(
          a,
          "trump-game-defense-choice",
          "mariash:trumpGameDefenseChoice",
          s.defenseOptions(this.holdsTrumpSeven(a)),
        );
        break;
      case "mariash:trumpGameDefenseChoice":
        s.declare(p, variant, "DEFENSE");
        if (variant === "PASS")
          s.record(p, "MAIN", "PASS", "DEFENSE passed TRUMP_GAME response");
        s.round(
          p,
          "DEFENSE",
          s.trumpSevenCalledBy ? ["MAIN", "SEVEN"] : ["MAIN"],
        );
        if (variant.startsWith("DOUBLE")) {
          s.record(
            p,
            variant === "DOUBLE_SEVEN" ? "SEVEN" : "MAIN",
            "PASS",
            "Legacy defense choice variant encountered; starting commitment negotiation",
          );
          s.choose(variant.replace("GAME", "MAIN"), this.players);
        }
        this.continueRound();
        break;
      case "mariash:trumpGameCommitmentChoice":
        s.choose(variant, this.players);
        this.continueRound();
        break;
      case "mariash:doubling":
        if (variant === "PASS")
          s.record(p, "MAIN", "PASS", "Game/main commitment pass");
        else
          s.record(
            p,
            "MAIN",
            "DOUBLE",
            "Game/main commitment doubling step",
            variant,
          );
        if (
          variant === "PASS" &&
          (p === this.declarer || this.nextPlayer(p) === this.declarer)
        )
          this.begin();
        else {
          if (variant !== "PASS") s.doublingVariant = variant;
          const level = levels.indexOf(s.doublingVariant ?? "PASS");
          this.offer(
            variant === "PASS" || p === this.declarer
              ? this.nextPlayer(p)
              : this.declarer,
            "doubling",
            "mariash:doubling",
            ["PASS", ...levels.slice(level + 1, level + 2)],
          );
        }
        break;
      case "common:moveCard":
        this.play(p, picked[0]);
        break;
      default:
        return false;
    }
    this.version++;
    return true;
  }
  private get declarer() {
    return this.players[this.declarerIndex];
  }
  private nextPlayer(p: string) {
    return this.players[(this.players.indexOf(p) + 1) % this.players.length];
  }
  private offerBindingResponse(p: string) {
    const variants = ["ACCEPT"];
    if (this.state.bindingVariant !== "SLAM" && !this.talonTakers.has(p))
      variants.push("DECLINE");
    this.offer(p, "binding-response", "mariash:bindingResponse", variants);
  }
  private bind(p: string, v: string) {
    this.declarerIndex = this.players.indexOf(p);
    this.state.bindingVariant = v;
    this.offerBindingResponse(this.nextPlayer(p));
  }
  private continueRound() {
    const r = this.state.trumpNegotiationState;
    if (r)
      this.offer(
        r.actorPlayerId,
        "trump-game-commitment-choice",
        "mariash:trumpGameCommitmentChoice",
        this.state.options(),
      );
    else this.begin();
  }
  private begin() {
    const p = this.declarer;
    for (const t of this.inZone(trump)) this.move(t, p + "/hand", p);
    this.state.doublingVariant ??= "PASS";
    this.phase = "PlayTricks";
    this.next(p);
  }
  private next(p: string) {
    if (!this.trick.length) this.state.tricks++;
    this.pick(
      p,
      "play-trick-card" +
        (this.trick.length ? "-" + (this.trick.length + 1) : ""),
      "common:moveCard",
      "table",
      legal(this.hand(p), this.trick, this.state.trumpSuit),
    );
  }
  private play(p: string, card: Card) {
    const s = this.state;
    const partner = card.rank === "Q" ? "K" : card.rank === "K" ? "Q" : null;
    const marriage =
      s.trumpSuit &&
      this.hand(p).some((c) => c.suit === card.suit && c.rank === partner);
    this.move(card, marriage ? "table/" + p : "table", "*");
    this.trick.push(card);
    const next = (this.players.indexOf(p) + 1) % 3;
    if (this.trick.length < 3) return this.next(this.players[next]);
    const winner =
      this.players[(next + winningIndex(this.trick, s.trumpSuit)) % 3];
    for (const t of this.inZone("table"))
      this.move(t, winner + "/trickPile", null);
    for (const t of this.trick)
      if (t.zone.startsWith("table/"))
        this.move(t, t.zone.slice(6) + "/trickPile", "*");
    this.reindex();
    this.trick = [];
    if (this.hand(winner).length) return this.next(winner);
    this.actions = [];
    this.actor = null;
    this.phase = "Scoring";
    if (s.trumpSuit) this.score(winner);
  }
  private score(winner: string) {
    const s = this.state,
      [a, b, c] = this.players;
    for (const p of this.players) {
      const pile = this.inZone(p + "/trickPile");
      s.pointsByPlayer[p] = pile.reduce(
        (sum, t) =>
          sum +
          (["10", "A"].includes(t.rank)
            ? 10
            : t.visible === "*"
              ? t.suit === s.trumpSuit
                ? 40
                : 20
              : 0),
        p === winner ? 10 : 0,
      );
    }
    const d = (s.declarerTeamPoints = s.pointsByPlayer[c]),
      f = (s.defenseTeamPoints = s.pointsByPlayer[a] + s.pointsByPlayer[b]);
    s.trumpGameResult =
      d > f ? "DECLARER_WIN" : d < f ? "DEFENSE_WIN" : "SPLIT";
    const seven = this.inZone(winner + "/trickPile")
      .slice(-3)
      .some((t) => t.rank === "7" && t.suit === s.trumpSuit);
    s.trumpSevenWinner = seven ? winner : "NOBODY";
    const base = trumpMultiplier(s.trumpSuit),
      points = Math.max(d, f);
    const bonus =
      d !== f && points > 100 ? 1 + Math.floor((points - 100) / 10) : 0;
    const pay = (s.trumpGamePaymentPerOpponent =
      base * 2 ** (levels.indexOf(s.doublingVariant!) + bonus));
    const extra = (s.trumpSevenPaymentPerOpponent = seven ? base : 0);
    const net = Math.sign(d - f) * pay + (winner === c ? extra : -extra);
    s.paymentNetByPlayer = {
      [a]: -net || 0,
      [b]: -net || 0,
      [c]: 2 * net || 0,
    };
    this.phase = "BindingPayment";
  }
}
