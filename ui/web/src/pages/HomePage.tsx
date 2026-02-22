import React, { useState } from "react";
import { apiRequest } from "../api/client";
import { useNavigate } from "react-router-dom";
import type { EngineGameResponse } from "../types";

export default function HomePage() {
    const nav = useNavigate();
    const [playerId, setPlayerId] = useState("p1");
    const [gameSeed, setGameSeed] = useState(() => String(Math.floor(Math.random() * 100000)));
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    async function onCreate() {
        const id = playerId.trim();
        if (!id) {
            setError("Player ID is required");
            return;
        }
        const seedRaw = gameSeed.trim();
        if (!seedRaw) {
            setError("Game seed is required");
            return;
        }
        const seedValue = Number(seedRaw);
        if (!Number.isFinite(seedValue) || !Number.isInteger(seedValue)) {
            setError("Game seed must be an integer");
            return;
        }
        setError(null);
        setLoading(true);
        try {
            const resp = await apiRequest<EngineGameResponse>("/engine/games", "POST", {
                ruleSetId: "marias:three-player:v1",
                gameSeed: seedValue,
                players: [{ id }],
                viewPlayerId: id,
            });
            localStorage.setItem(`playerId:${resp.id}`, id);
            nav(`/game/${resp.id}`);
        } catch (e: unknown) {
            setError(e instanceof Error ? e.message : String(e));
        } finally {
            setLoading(false);
        }
    }

    return (
        <div>
            <h2>Create a game</h2>
            <div style={{ display: "grid", gap: 8, maxWidth: 360 }}>
                <label>
                    Your player ID
                    <input
                        value={playerId}
                        onChange={(e) => setPlayerId(e.target.value)}
                        style={{ width: "100%" }}
                        placeholder="e.g. p1"
                    />
                </label>
                <label>
                    Game seed
                    <input
                        type="number"
                        inputMode="numeric"
                        value={gameSeed}
                        onChange={(e) => setGameSeed(e.target.value)}
                        style={{ width: "100%" }}
                        placeholder="e.g. 12345"
                    />
                </label>
                <button onClick={onCreate} disabled={loading}>
                    {loading ? "Creating..." : "Create Game"}
                </button>
            </div>
            {error && <p style={{ color: "crimson" }}>{error}</p>}
        </div>
    );
}
