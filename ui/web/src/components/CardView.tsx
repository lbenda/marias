import React from "react";
import { isRedSuit } from "../../../../src/deck";
import type { EngineCardDto } from "../types";

export const SUIT_SYMBOLS: Record<string, string> = {
    spades: "♠",
    clubs: "♣",
    diamonds: "♦",
    hearts: "♥",
};

export function suitColor(suitId: string): string {
    return isRedSuit(suitId) ? "crimson" : "black";
}

export function cardLabel(card: EngineCardDto): string {
    if (!card.suitId || !card.rankId) return "?";
    return `${card.rankId}${SUIT_SYMBOLS[card.suitId] ?? card.suitId}`;
}

const cardSvgs = import.meta.glob("../assets/cards/*.svg", { eager: true, as: "url" });

function cardSvgUrl(rank: string, suitId: string): string | undefined {
    const key = `../assets/cards/${rank}_${suitId}.svg`;
    return cardSvgs[key] as string | undefined;
}

export type CardViewProps = {
    card: EngineCardDto;
    onClick?: () => void;
    selected?: boolean;
    highlight?: boolean;
};

export function CardView({ card, onClick, selected, highlight }: CardViewProps) {
    const faceDown = !card.suitId;
    const rank = card.rankId ? String(card.rankId).toUpperCase() : "?";
    const svgUrl = (!faceDown && card.suitId) ? cardSvgUrl(rank, card.suitId) : undefined;
    return (
        <div
            onClick={onClick}
            style={{
                width: 56,
                height: 80,
                border: selected ? "3px solid gold" : highlight ? "2px solid blue" : "1px solid #ccc",
                borderRadius: 8,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: 18,
                fontWeight: "bold",
                color: faceDown ? "#666" : (card.suitId ? suitColor(card.suitId) : "#666"),
                background: faceDown ? "linear-gradient(135deg, #4a5568 25%, #2d3748 75%)" : "transparent",
                userSelect: "none",
                cursor: onClick ? "pointer" : "default",
                boxShadow: selected ? "0 0 8px gold" : "none",
                transition: "all 0.2s",
            }}
            title={faceDown ? "Face down" : `${card.rankId} of ${card.suitId}`}
        >
            {faceDown
                ? "🂠"
                : svgUrl
                    ? <img src={svgUrl} alt={cardLabel(card)} style={{ width: "100%", height: "100%", borderRadius: 6, display: "block" }} />
                    : cardLabel(card)
            }
        </div>
    );
}
