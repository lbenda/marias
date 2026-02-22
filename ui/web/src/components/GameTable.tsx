import React from "react";
import type { EngineGameResponse, EngineCardDto, EngineZoneDto } from "../types";
import { CardView } from "./CardView";

const CARD_W = 56;
const CARD_H = 80;
const SINGLE_ROW_THRESHOLD = 6;
/** Horizontal offset between each fanned extra-visible card in a pile. */
const FAN_STEP = 14;

type CardInteraction = {
    availableCardIds: string[];
    selectedCardIds: string[];
    onCardClick: (cardId: string) => void;
};

// ── LIST display ───────────────────────────────────────────────────────────────

function ListZoneDisplay({ cards, interaction }: { cards: EngineCardDto[]; interaction: CardInteraction }) {
    const singleRow = cards.length <= SINGLE_ROW_THRESHOLD;
    return (
        <div style={{ display: "flex", flexWrap: singleRow ? "nowrap" : "wrap", gap: 4 }}>
            {cards.map((c, i) => {
                const isAvailable = c.id ? interaction.availableCardIds.includes(c.id) : false;
                const isSelected = c.id ? interaction.selectedCardIds.includes(c.id) : false;
                return (
                    <CardView
                        key={c.id ?? i}
                        card={c}
                        onClick={(isAvailable && c.id) ? () => interaction.onCardClick(c.id!) : undefined}
                        selected={isSelected}
                        highlight={isAvailable && !isSelected}
                    />
                );
            })}
        </div>
    );
}

// ── PILE display (STACK, BAG, QUEUE) ─────────────────────────────────────────

/**
 * Pile-style zone display used for STACK, BAG, and QUEUE kinds.
 *
 * - STACK / BAG: highest-index card on top
 * - QUEUE:       lowest-index card on top
 *
 * Extra visible cards (those with suitId revealed, beyond the top card) are shown
 * rotated 90° clockwise and fanned to the right of the main card.
 * The total card count is overlaid in the centre of the top card.
 */
function PileZoneDisplay({ cards, kind, interaction }: { cards: EngineCardDto[]; kind: string; interaction: CardInteraction }) {
    if (cards.length === 0) return null;

    const sorted = [...cards].sort((a, b) => a.index - b.index);
    const topIdx = kind === "QUEUE" ? 0 : sorted.length - 1;
    const topCard = sorted[topIdx];
    // Visible cards other than the top card (has suitId), capped at 3 for display
    const extraVisible = sorted
        .filter((_, i) => i !== topIdx)
        .filter(c => c.suitId)
        .slice(0, 3);

    const isAvailable = topCard.id ? interaction.availableCardIds.includes(topCard.id) : false;
    const isSelected = topCard.id ? interaction.selectedCardIds.includes(topCard.id) : false;

    // After rotate(90deg) with transformOrigin "top left", a card positioned at
    // (left: L, top: CARD_W) visually occupies x=[L, L+CARD_H], y=[0, CARD_W].
    // Container must be wide enough to accommodate all fanned cards.
    const containerW = extraVisible.length > 0
        ? CARD_W + CARD_H + (extraVisible.length - 1) * FAN_STEP
        : CARD_W;

    return (
        <div style={{ position: "relative", width: containerW, height: CARD_H }}>
            {/* Depth: offset shadow layers behind the main card */}
            {cards.length > 1 && (
                <>
                    <div style={{ position: "absolute", top: 2, left: 2, width: CARD_W, height: CARD_H, borderRadius: 8, border: "1px solid rgba(255,255,255,0.2)", background: "rgba(180,180,180,0.15)", zIndex: 0 }} />
                    <div style={{ position: "absolute", top: 4, left: 4, width: CARD_W, height: CARD_H, borderRadius: 8, border: "1px solid rgba(255,255,255,0.1)", background: "rgba(180,180,180,0.1)", zIndex: 0 }} />
                </>
            )}

            {/* Extra visible cards rotated 90° clockwise, fanned to the right */}
            {extraVisible.map((c, i) => (
                <div
                    key={c.id ?? i}
                    style={{
                        position: "absolute",
                        top: CARD_W,    // compensates so the rotated card lands in y=[0, CARD_W]
                        left: CARD_W + i * FAN_STEP,
                        transform: "rotate(90deg)",
                        transformOrigin: "top left",
                        opacity: 0.75 - i * 0.1,
                        zIndex: 1 + i,
                    }}
                >
                    <CardView card={c} />
                </div>
            ))}

            {/* Main top card */}
            <div style={{ position: "absolute", top: 0, left: 0, zIndex: 10 }}>
                <CardView
                    card={topCard}
                    onClick={(isAvailable && topCard.id) ? () => interaction.onCardClick(topCard.id!) : undefined}
                    selected={isSelected}
                    highlight={isAvailable && !isSelected}
                />
            </div>

            {/* Count badge centred on the top card */}
            {cards.length > 1 && (
                <div style={{
                    position: "absolute",
                    top: CARD_H / 2,
                    left: CARD_W / 2,
                    transform: "translate(-50%, -50%)",
                    background: "rgba(0,0,0,0.75)",
                    color: "white",
                    fontSize: 14,
                    fontWeight: "bold",
                    padding: "2px 6px",
                    borderRadius: 6,
                    pointerEvents: "none",
                    zIndex: 11,
                }}>
                    {cards.length}
                </div>
            )}
        </div>
    );
}

// ── Trick pile display ───────────────────────────────────────────────────────

function TrickPileDisplay({ cards }: { cards: EngineCardDto[] }) {
    if (cards.length === 0) {
        return (
            <div style={{
                width: CARD_W,
                height: CARD_H,
                borderRadius: 8,
                border: "1px dashed rgba(255,255,255,0.35)",
                color: "rgba(255,255,255,0.5)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: 11,
                textTransform: "uppercase",
                letterSpacing: "0.05em",
            }}>
                empty
            </div>
        );
    }

    const sorted = [...cards].sort((a, b) => a.index - b.index);
    const topCard = sorted[sorted.length - 1];
    const faceUpCard = [...sorted].reverse().find(c => c.suitId && c.rankId) ?? null;
    const baseCard = faceUpCard && faceUpCard.id === topCard.id
        ? { ...topCard, suitId: null, rankId: null }
        : topCard;

    const containerW = faceUpCard ? CARD_W + CARD_H : CARD_W;

    return (
        <div style={{ position: "relative", width: containerW, height: CARD_H }}>
            {cards.length > 1 && (
                <>
                    <div style={{ position: "absolute", top: 2, left: 2, width: CARD_W, height: CARD_H, borderRadius: 8, border: "1px solid rgba(255,255,255,0.2)", background: "rgba(180,180,180,0.15)", zIndex: 0 }} />
                    <div style={{ position: "absolute", top: 4, left: 4, width: CARD_W, height: CARD_H, borderRadius: 8, border: "1px solid rgba(255,255,255,0.1)", background: "rgba(180,180,180,0.1)", zIndex: 0 }} />
                </>
            )}

            {faceUpCard && (
                <div
                    style={{
                        position: "absolute",
                        top: CARD_W,
                        left: CARD_W,
                        transform: "rotate(90deg)",
                        transformOrigin: "top left",
                        zIndex: 2,
                    }}
                >
                    <CardView card={faceUpCard} />
                </div>
            )}

            <div style={{ position: "absolute", top: 0, left: 0, zIndex: 10 }}>
                <CardView card={baseCard} />
            </div>

            <div style={{
                position: "absolute",
                top: CARD_H / 2,
                left: CARD_W / 2,
                transform: "translate(-50%, -50%)",
                background: "rgba(0,0,0,0.75)",
                color: "white",
                fontSize: 14,
                fontWeight: "bold",
                padding: "2px 6px",
                borderRadius: 6,
                pointerEvents: "none",
                zIndex: 11,
            }}>
                {cards.length}
            </div>
        </div>
    );
}

// ── Trick pile section ───────────────────────────────────────────────────────

type TrickPileSectionProps = {
    label: string;
    cards: EngineCardDto[];
};

function TrickPileSection({ label, cards }: TrickPileSectionProps) {
    return (
        <div style={{
            background: "rgba(0,0,0,0.25)",
            borderRadius: 8,
            padding: "6px 8px",
            display: "inline-flex",
            flexDirection: "column",
            gap: 4,
            alignItems: "flex-start",
        }}>
            <div style={{
                fontSize: 11,
                color: "rgba(255,255,255,0.7)",
                textTransform: "uppercase",
                letterSpacing: "0.05em",
            }}>
                {label}
            </div>
            <TrickPileDisplay cards={cards} />
        </div>
    );
}

// ── Zone section wrapper ───────────────────────────────────────────────────────

type ZoneSectionProps = {
    label: string;
    zone: EngineZoneDto;
    cards: EngineCardDto[];
    interaction: CardInteraction;
};

function ZoneSection({ label, zone, cards, interaction }: ZoneSectionProps) {
    const isPile = zone.kind === "STACK" || zone.kind === "BAG" || zone.kind === "QUEUE";
    return (
        <div style={{
            background: "rgba(0,0,0,0.25)",
            borderRadius: 8,
            padding: "6px 8px",
            display: "inline-flex",
            flexDirection: "column",
            gap: 4,
        }}>
            <div style={{
                fontSize: 11,
                color: "rgba(255,255,255,0.7)",
                textTransform: "uppercase",
                letterSpacing: "0.05em",
            }}>
                {label}
            </div>
            {isPile
                ? <PileZoneDisplay cards={cards} kind={zone.kind} interaction={interaction} />
                : <ListZoneDisplay cards={cards} interaction={interaction} />
            }
        </div>
    );
}

// ── Main GameTable ─────────────────────────────────────────────────────────────

type GameTableProps = {
    game: EngineGameResponse;
    /** Path of the zone representing the active trick / play area. Shown at the top. */
    tableZonePath?: string;
    activePlayerId?: string | null;
    availableCardIds: string[];
    selectedCardIds: string[];
    onCardClick: (cardId: string) => void;
};

/**
 * Rectangular felt table.
 *
 * Layout:
 *  - TOP:    Direct trick cards on tableZonePath + any direct sub-zones
 *            (parent === tableZonePath) shown as labelled zone-kind-aware rectangles.
 *  - BOTTOM: Other top-level shared zones (no "/" in path, parent = null, not table).
 *
 * Zone kind rendering:
 *  - LIST        → cards in a row, wrapping when count > SINGLE_ROW_THRESHOLD
 *  - STACK / BAG → pile: highest-index card on top, count badge, extra visible cards rotated 90°
 *  - QUEUE       → pile: lowest-index card on top
 */
export function GameTable({
    game,
    tableZonePath = "table",
    activePlayerId,
    availableCardIds,
    selectedCardIds,
    onCardClick,
}: GameTableProps) {
    if (game.zones.length === 0) return null;

    const interaction: CardInteraction = { availableCardIds, selectedCardIds, onCardClick };

    const sortedCards = (zonePath: string): EngineCardDto[] =>
        game.cards.filter(c => c.zone === zonePath).sort((a, b) => a.index - b.index);

    // Direct trick cards currently played on the table surface
    const tableDirectCards = sortedCards(tableZonePath);

    // Sub-zones of the table: zones whose path starts with "<tableZonePath>/" — non-empty only.
    const tableSubZones: { zone: EngineZoneDto; cards: EngineCardDto[] }[] = game.zones
        .filter(z => z.path.startsWith(tableZonePath + "/"))
        .map(z => ({ zone: z, cards: sortedCards(z.path) }))
        .filter(({ cards }) => cards.length > 0);

    // Player trick piles (playerId/trickPile) — show all, even if empty.
    const trickPileZones: { zone: EngineZoneDto; cards: EngineCardDto[] }[] = game.zones
        .filter(z => z.path.endsWith("/trickPile"))
        .map(z => ({ zone: z, cards: sortedCards(z.path) }))
        .sort((a, b) => a.zone.path.localeCompare(b.zone.path));

    const seatOrder = game.players.map(p => p.id);
    const activeIndex = activePlayerId ? seatOrder.indexOf(activePlayerId) : -1;
    const bottomPlayerId = activeIndex >= 0 ? activePlayerId! : seatOrder[0];
    const rightPlayerId = seatOrder.length > 1
        ? seatOrder[(activeIndex >= 0 ? activeIndex + 1 : 1) % seatOrder.length]
        : null;
    const leftPlayerId = seatOrder.length > 2
        ? seatOrder[(activeIndex >= 0 ? activeIndex + 2 : 2) % seatOrder.length]
        : null;

    const trickPileByPlayer = new Map<string, EngineCardDto[]>();
    trickPileZones.forEach(({ zone, cards }) => {
        const playerId = zone.path.split("/")[0];
        trickPileByPlayer.set(playerId, cards);
    });

    const seatTrickPiles = [
        { position: "left", playerId: leftPlayerId },
        { position: "bottom", playerId: bottomPlayerId },
        { position: "right", playerId: rightPlayerId },
    ].filter(seat => seat.playerId);

    // Other shared zones: no "/" in path, parent = null, not the table itself — non-empty only.
    const sharedZones: { zone: EngineZoneDto; cards: EngineCardDto[] }[] = game.zones
        .filter(z => !z.path.includes("/") && z.parent === null && z.path !== tableZonePath)
        .map(z => ({ zone: z, cards: sortedCards(z.path) }))
        .filter(({ cards }) => cards.length > 0);

    return (
        <div style={{
            background: "radial-gradient(ellipse at center, #2e7d3a 0%, #1b5526 100%)",
            border: "3px solid #163d1b",
            borderRadius: 16,
            padding: 16,
            marginBottom: 16,
            display: "flex",
            flexDirection: "column",
            gap: 12,
        }}>
            {/* Row 1: direct trick cards on the table surface */}
            {tableDirectCards.length > 0 && (
                <div style={{
                    display: "flex",
                    flexWrap: "wrap",
                    gap: 8,
                    justifyContent: "center",
                    alignItems: "center",
                    minHeight: CARD_H + 10,
                }}>
                    {tableDirectCards.map((c, i) => (
                        <CardView key={c.id ?? i} card={c} />
                    ))}
                </div>
            )}

            {/* Row 2: sub-zones of the table (e.g. deck, trump, talon) */}
            {tableSubZones.length > 0 && (
                <div style={{
                    display: "flex",
                    flexWrap: "wrap",
                    gap: 8,
                    justifyContent: "center",
                    alignItems: "flex-start",
                }}>
                    {tableSubZones.map(({ zone, cards }) => (
                        <ZoneSection
                            key={zone.path}
                            label={zone.path.split("/").pop() ?? zone.path}
                            zone={zone}
                            cards={cards}
                            interaction={interaction}
                        />
                    ))}
                </div>
            )}

            {/* Row 3: trick piles for each player */}
            {seatTrickPiles.length > 0 && (
                <div style={{
                    display: "grid",
                    gridTemplateColumns: "1fr auto 1fr",
                    alignItems: "center",
                    gap: 12,
                    paddingTop: 4,
                }}>
                    {seatTrickPiles.map(seat => {
                        const playerId = seat.playerId!;
                        const cards = trickPileByPlayer.get(playerId) ?? [];
                        return (
                            <div
                                key={`${seat.position}-${playerId}`}
                                style={{
                                    display: "flex",
                                    justifyContent: seat.position === "left" ? "flex-start" : seat.position === "right" ? "flex-end" : "center",
                                }}
                            >
                                <TrickPileSection
                                    label={`${playerId} trick pile`}
                                    cards={cards}
                                />
                            </div>
                        );
                    })}
                </div>
            )}

            {/* Placeholder when the whole table is empty */}
            {tableDirectCards.length === 0 && tableSubZones.length === 0 && seatTrickPiles.length === 0 && (
                <div style={{
                    display: "flex",
                    justifyContent: "center",
                    alignItems: "center",
                    minHeight: CARD_H + 10,
                }}>
                    <span style={{ color: "rgba(255,255,255,0.25)", fontSize: 13, fontStyle: "italic" }}>
                        — table is empty —
                    </span>
                </div>
            )}

            {/* Bottom: other top-level shared zones */}
            {sharedZones.length > 0 && (
                <div style={{
                    display: "flex",
                    flexWrap: "wrap",
                    gap: 8,
                    alignItems: "flex-end",
                }}>
                    {sharedZones.map(({ zone, cards }) => (
                        <ZoneSection
                            key={zone.path}
                            label={zone.path}
                            zone={zone}
                            cards={cards}
                            interaction={interaction}
                        />
                    ))}
                </div>
            )}
        </div>
    );
}
