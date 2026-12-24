export const levels = [
  "PASS",
  "DOUBLE",
  "REDOUBLE",
  "RAISE",
  "RERAISE",
  "SURGE",
  "RESURGE",
];
type Track = "MAIN" | "SEVEN";
type Decision = {
  playerId: string;
  track: Track;
  action: "DECLARE" | "PASS" | "DOUBLE";
  note: string;
  doublingVariant: string | null;
};
type Round = {
  openTracks: Track[];
  actorPlayerId: string;
  side: "DEFENSE" | "DECLARER";
  defenseStep: number;
  firstDefenseRoundDoubledTracks: Track[];
};
export class Contract {
  bindingVariant: string | null = null;
  doublingVariant: string | null = null;
  turnCount = 0;
  tricks = 0;
  trumpSuit: string | null = null;
  trumpGameDeclaration: string | null = null;
  trumpContractState: { mainCommitment: string; decisions: Decision[] } | null =
    null;
  trumpNegotiationState: Round | null = null;
  trumpHundredCalledBy: string | null = null;
  trumpSevenCalledBy: string | null = null;
  trumpSevenDoublingVariant: string | null = null;
  pointsByPlayer: Record<string, number> = {};
  declarerTeamPoints: number | null = null;
  defenseTeamPoints: number | null = null;
  trumpGameResult: string | null = null;
  trumpSevenWinner: string | null = null;
  paymentNetByPlayer: Record<string, number> = {};
  trumpGamePaymentPerOpponent: number | null = null;
  trumpSevenPaymentPerOpponent: number | null = null;
  record(
    playerId: string,
    track: Track,
    action: Decision["action"],
    note: string,
    doublingVariant: string | null = null,
  ) {
    this.trumpContractState ??= { mainCommitment: "GAME", decisions: [] };
    this.trumpContractState.decisions.push({
      playerId,
      track,
      action,
      doublingVariant,
      note,
    });
  }
  declare(player: string, variant: string, side: string) {
    if (variant.includes("HUNDRED")) {
      this.trumpHundredCalledBy = player;
      this.record(player, "MAIN", "DECLARE", side + " called HUNDRED");
      this.trumpContractState!.mainCommitment = "HUNDRED";
    }
    if (variant.includes("SEVEN") && !variant.startsWith("DOUBLE")) {
      this.trumpSevenCalledBy = player;
      this.record(player, "SEVEN", "DECLARE", side + " called SEVEN");
    }
  }
  defenseOptions(holdsTrumpSeven: boolean) {
    const v = ["PASS", "DOUBLE_GAME"];
    if (!this.trumpHundredCalledBy) v.push("DECLARE_HUNDRED");
    if (holdsTrumpSeven && !this.trumpSevenCalledBy) v.push("DECLARE_SEVEN");
    if (
      holdsTrumpSeven &&
      !this.trumpHundredCalledBy &&
      !this.trumpSevenCalledBy
    )
      v.push("DECLARE_HUNDRED_SEVEN");
    if (this.trumpSevenCalledBy) v.push("DOUBLE_SEVEN", "DOUBLE_BOTH");
    return v;
  }
  round(
    actorPlayerId: string,
    side: Round["side"],
    openTracks: Track[],
    defenseStep = 1,
    firstDefenseRoundDoubledTracks: Track[] = [],
  ) {
    this.trumpNegotiationState = {
      actorPlayerId,
      side,
      openTracks,
      defenseStep,
      firstDefenseRoundDoubledTracks,
    };
  }
  key(track: Track) {
    return track === "MAIN"
      ? ("doublingVariant" as const)
      : ("trumpSevenDoublingVariant" as const);
  }
  options() {
    const tracks = this.trumpNegotiationState!.openTracks.filter(
      (t) => this[this.key(t)] !== "RESURGE",
    );
    const v = ["PASS_ALL"];
    if (tracks.includes("MAIN")) v.push("DOUBLE_MAIN");
    if (tracks.includes("SEVEN")) v.push("DOUBLE_SEVEN");
    if (tracks.length === 2)
      v.push("DOUBLE_BOTH", "PASS_MAIN_DOUBLE_SEVEN", "PASS_SEVEN_DOUBLE_MAIN");
    return v;
  }
  choose(variant: string, players: string[]) {
    if (!this.options().includes(variant)) throw Error("Illegal commitment");
    const r = this.trumpNegotiationState!;
    const doubled = r.openTracks.filter(
      (t) => variant === "DOUBLE_BOTH" || variant.endsWith("DOUBLE_" + t),
    );
    const passed = r.openTracks.filter((t) => !doubled.includes(t));
    for (const t of doubled) {
      const key = this.key(t),
        level = levels[levels.indexOf(this[key] ?? "PASS") + 1];
      this[key] = level;
      this.record(
        r.actorPlayerId,
        t,
        "DOUBLE",
        "TRUMP commitment double/redouble",
        level,
      );
    }
    for (const t of passed)
      this.record(r.actorPlayerId, t, "PASS", "TRUMP commitment pass");
    this.trumpNegotiationState = null;
    if (r.side === "DECLARER") {
      if (doubled.length) this.round(players[0], "DEFENSE", doubled);
    } else if (r.defenseStep === 1 && passed.length)
      this.round(players[1], "DEFENSE", passed, 2, doubled);
    else {
      const tracks = [...r.firstDefenseRoundDoubledTracks, ...doubled];
      if (tracks.length) this.round(players[2], "DECLARER", tracks);
    }
  }
}
