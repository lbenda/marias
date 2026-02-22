import React from "react";
import type { EngineGameResponse } from "../types";

interface GameInfoProps {
    game: EngineGameResponse;
}

/**
 * Generic component to show game information, including public parameters from customState.
 */
export function GameInfo({ game }: GameInfoProps) {
    if (!game.customState || Object.keys(game.customState).length === 0) {
        return null;
    }

    return (
        <div style={{ marginBottom: 12, padding: 10, background: "#eef4ff", borderRadius: 8, border: "1px solid #c0d4f5" }}>
            <strong>Game info:</strong>
            <div style={{ display: "flex", flexWrap: "wrap", gap: "4px 20px", marginTop: 4 }}>
                {Object.entries(game.customState).map(([key, value]) => (
                    value != null && (
                        <span key={key} style={{ fontSize: 13 }}>
                            <span style={{ color: "#555" }}>{key}:</span>{" "}
                            <strong>{String(value)}</strong>
                        </span>
                    )
                ))}
            </div>
        </div>
    );
}
