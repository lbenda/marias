import React, { useState } from "react";
import { apiRequest } from "../api/client";
import { useNavigate } from "react-router-dom";
import type { EngineGameResponse } from "../types";

export default function JoinPage() {
    const nav = useNavigate();
    const [gameId, setGameId] = useState("");
    const [playerId, setPlayerId] = useState("p2");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    async function onJoin() {
        const gid = gameId.trim();
        const pid = playerId.trim();
        if (!gid) { setError("Game ID is required"); return; }
        if (!pid) { setError("Player ID is required"); return; }
        setError(null);
        setLoading(true);
        try {
            // Get current state to determine next join action ID
            const state = await apiRequest<EngineGameResponse>(
                `/engine/games/${gid}/players/${pid}`, "GET"
            );
            const existingCount = state.players.length;
            const actionId = `joinPlayer-${existingCount + 1}`;

            await apiRequest<EngineGameResponse>(
                `/engine/games/${gid}/players/${pid}/actions`, "POST",
                { actionId, params: { playerId: pid } }
            );
            localStorage.setItem(`playerId:${gid}`, pid);
            nav(`/game/${gid}`);
        } catch (e: unknown) {
            setError(e instanceof Error ? e.message : String(e));
        } finally {
            setLoading(false);
        }
    }

    return (
        <div>
            <h2>Join a game</h2>
            <div style={{ display: "grid", gap: 8, maxWidth: 360 }}>
                <label>
                    Game ID
                    <input
                        value={gameId}
                        onChange={(e) => setGameId(e.target.value)}
                        style={{ width: "100%" }}
                    />
                </label>
                <label>
                    Your player ID
                    <input
                        value={playerId}
                        onChange={(e) => setPlayerId(e.target.value)}
                        style={{ width: "100%" }}
                        placeholder="e.g. p2"
                    />
                </label>
                <button onClick={onJoin} disabled={loading || !gameId.trim()}>
                    {loading ? "Joining..." : "Join"}
                </button>
            </div>
            {error && <p style={{ color: "crimson" }}>{error}</p>}
        </div>
    );
}
