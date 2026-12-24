import React, { useEffect, useMemo, useState, useCallback } from "react";
import { useParams } from "react-router-dom";
import { apiRequest } from "../api/client";
import { useTransport } from "../hooks/useTransport";
import { ConnectionIndicator } from "../components/ConnectionIndicator";
import { GameInfo } from "../components/GameInfo";
import { CardView } from "../components/CardView";
import { GameTable } from "../components/GameTable";
import type { EngineGameResponse, EngineCardDto, EngineActionDto, ChooseCardsParams } from "../types";

// --- Main GamePage ---

export default function GamePage() {
    const { gameId } = useParams<{ gameId: string }>();
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [game, setGame] = useState<EngineGameResponse | null>(null);
    const [activePlayerId, setActivePlayerId] = useState<string | null>(null);
    const [selectedCardIds, setSelectedCardIds] = useState<string[]>([]);
    const [selectedActionId, setSelectedActionId] = useState<string | null>(null);
    const [joinPlayerId, setJoinPlayerId] = useState("");
    const [joining, setJoining] = useState(false);
    const [autoSwitch, setAutoSwitch] = useState<boolean>(() => {
        return localStorage.getItem("autoSwitch") === "true";
    });

    // Real-time transport
    const { state: transportState, connectionStatus } = useTransport(gameId ?? null, activePlayerId);

    useEffect(() => {
        if (transportState) setGame(transportState);
    }, [transportState]);

    // Restore player from localStorage
    const defaultPlayerId = useMemo(() => {
        if (!gameId) return null;
        return localStorage.getItem(`playerId:${gameId}`);
    }, [gameId]);

    useEffect(() => {
        if (defaultPlayerId && !activePlayerId) setActivePlayerId(defaultPlayerId);
    }, [defaultPlayerId, activePlayerId]);

    const playerId = activePlayerId;

    const loadGame = useCallback(async () => {
        if (!gameId || !playerId) return;
        setError(null);
        if (!game) setLoading(true);
        try {
            const resp = await apiRequest<EngineGameResponse>(
                `/engine/games/${gameId}/players/${playerId}`, "GET"
            );
            setGame(resp);
        } catch (e: unknown) {
            setError(e instanceof Error ? e.message : String(e));
        } finally {
            setLoading(false);
        }
    }, [gameId, playerId, game]);

    // Initial load
    useEffect(() => {
        void loadGame();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [gameId, playerId]);

    // Dispatch an action to the engine
    const dispatch = useCallback(async (req: { actionId?: string; kind?: string; params?: Record<string, unknown> }) => {
        if (!gameId || !playerId) return;
        setError(null);
        setLoading(true);
        try {
            const resp = await apiRequest<EngineGameResponse>(
                `/engine/games/${gameId}/players/${playerId}/actions`, "POST", req
            );
            setGame(resp);
            setSelectedCardIds([]);
        } catch (e: unknown) {
            setError(e instanceof Error ? e.message : String(e));
        } finally {
            setLoading(false);
        }
    }, [gameId, playerId]);

    const handlePlayerChange = (newPlayerId: string) => {
        setActivePlayerId(newPlayerId);
        setSelectedCardIds([]);
        setError(null);
        if (gameId) localStorage.setItem(`playerId:${gameId}`, newPlayerId);
    };

    const handleJoin = async () => {
        const pid = joinPlayerId.trim();
        if (!gameId || !pid) return;
        setError(null);
        setJoining(true);
        try {
            const resp = await apiRequest<EngineGameResponse>(
                `/engine/games/${gameId}/players/${pid}/actions`, "POST",
                { kind: "common:joinToGame", params: { playerId: pid } }
            );
            setGame(resp);
            setActivePlayerId(pid);
            setJoinPlayerId("");
            localStorage.setItem(`playerId:${gameId}`, pid);
        } catch (e: unknown) {
            setError(e instanceof Error ? e.message : String(e));
        } finally {
            setJoining(false);
        }
    };

    useEffect(() => {
        localStorage.setItem("autoSwitch", String(autoSwitch));
    }, [autoSwitch]);

    // Auto-switch logic
    useEffect(() => {
        if (autoSwitch && game?.awaiting?.playerId && game.awaiting.playerId !== activePlayerId) {
            setActivePlayerId(game.awaiting.playerId);
            localStorage.setItem(`playerId:${gameId}`, game.awaiting.playerId);
        }
    }, [autoSwitch, game?.awaiting?.playerId, activePlayerId, gameId]);

    // Cards in the active player's hand zone, sorted by index
    const handCards = useMemo<EngineCardDto[]>(() => {
        if (!game || !playerId) return [];
        return game.cards
            .filter(c => c.zone === `${playerId}/hand`)
            .sort((a, b) => a.index - b.index);
    }, [game, playerId]);

    // All ChooseCards actions — there may be more than one simultaneously.
    const chooseCardsActions = useMemo<EngineActionDto[]>(() => {
        if (!game) return [];
        return game.allowedActions.filter(a => a.interaction === "ChooseCards");
    }, [game]);

    // Map cardId → the ChooseCards action it belongs to, for O(1) lookup on click.
    const cardToAction = useMemo(() => {
        const map = new Map<string, EngineActionDto>();
        chooseCardsActions.forEach(action => {
            const params = action.params as unknown as ChooseCardsParams;
            (params?.availableCardIds ?? []).forEach(id => map.set(id, action));
        });
        return map;
    }, [chooseCardsActions]);

    // Union of all available card IDs across every ChooseCards action.
    const availableCardIds = useMemo<string[]>(() => Array.from(cardToAction.keys()), [cardToAction]);

    // The action the user is currently accumulating a selection for.
    const activeChooseCardsAction = useMemo<EngineActionDto | null>(() =>
        game?.allowedActions.find(a => a.id === selectedActionId) ?? null,
        [game, selectedActionId]
    );
    const activeParams = activeChooseCardsAction?.params as unknown as ChooseCardsParams | null;
    const minCount = activeParams?.minCount ?? 1;
    const maxCount = activeParams?.maxCount ?? 1;

    // Click a card: find which action owns it, then auto-dispatch or accumulate.
    const handleCardClick = (cardId: string) => {
        const action = cardToAction.get(cardId);
        if (!action) return;
        const params = action.params as unknown as ChooseCardsParams;
        const min = params?.minCount ?? 1;
        const max = params?.maxCount ?? 1;

        // Reset accumulated selection when switching to a different action.
        const current = selectedActionId === action.id ? selectedCardIds : [];
        const next = current.includes(cardId)
            ? current.filter(id => id !== cardId)
            : current.length < max
                ? [...current, cardId]
                : [...current.slice(1), cardId];

        if (min === max && next.length === min) {
            void dispatch({ actionId: action.id, params: { cardIds: next } });
            setSelectedActionId(null);
        } else {
            setSelectedCardIds(next);
            setSelectedActionId(action.id);
        }
    };

    const canConfirmCards = activeChooseCardsAction !== null
        && selectedCardIds.length >= minCount
        && selectedCardIds.length <= maxCount;

    const handleConfirmCards = () => {
        if (!activeChooseCardsAction || !canConfirmCards) return;
        void dispatch({ actionId: activeChooseCardsAction.id, params: { cardIds: selectedCardIds } });
    };

    // Actions split by interaction type
    const chooseVariantActions = useMemo<EngineActionDto[]>(() => {
        if (!game) return [];
        return game.allowedActions.filter(a => a.interaction === "ChooseVariant");
    }, [game]);

    const executeOnlyActions = useMemo<EngineActionDto[]>(() => {
        if (!game) return [];
        return game.allowedActions.filter(a => a.interaction === "ExecuteOnly");
    }, [game]);

    const gameSpecificActions = useMemo<EngineActionDto[]>(() => {
        if (!game) return [];
        return game.allowedActions.filter(a => a.interaction === "GameSpecific");
    }, [game]);

    const actionLabel = (action: EngineActionDto): string => {
        // Strip namespace prefix for display
        const kind = action.kind.split(":").pop() ?? action.kind;
        return kind.replace(/([A-Z])/g, " $1").trim();
    };
    const variantLabel = (actionId: string, variant: string): string => {
        const labels: Record<string, string> = {
            TRUMP_GAME: "Trump Game",
            MISERE: "Misère",
            SLAM: "Slam",
            ACCEPT: "Good / Accept",
            DECLINE: "Take talon / Override",
            PASS: "Pass",
            NOTHING: "Nothing",
            SEVEN: "Seven",
            HUNDRED: "Hundred",
            HUNDRED_SEVEN: "Hundred-Seven",
        };
        return actionId === "binding" || actionId === "binding-response"
            ? labels[variant] ?? variant
            : variant;
    };

    if (loading && !game) {
        return <div style={{ padding: 40 }}><h3>Loading game...</h3></div>;
    }

    if (!game) {
        return (
            <div style={{ padding: 20 }}>
                <h2>Game {gameId}</h2>
                <h3>Game not found or failed to load.</h3>
                {error && <p style={{ color: "crimson" }}>{error}</p>}
                <button onClick={loadGame}>Retry</button>
            </div>
        );
    }

    const awaiting = game.awaiting;
    const isMyTurn = awaiting?.playerId === playerId;

    return (
        <div>
            {/* Header */}
            <div style={{ display: "flex", alignItems: "center", gap: 16, marginBottom: 16 }}>
                <h2 style={{ margin: 0 }}>Game</h2>
                <span style={{ color: "#666", fontSize: 12, fontFamily: "monospace" }}>{gameId}</span>
                <ConnectionIndicator status={connectionStatus} />
            </div>

            {/* Player selector and Join */}
            <div style={{ display: "flex", flexWrap: "wrap", gap: 16, marginBottom: 16, alignItems: "flex-end" }}>
                <div style={{ padding: 12, background: "#f8f9fa", borderRadius: 8, border: "1px solid #dee2e6", flex: "0 0 auto", display: "flex", alignItems: "center" }}>
                    <label style={{ display: "flex", alignItems: "center", gap: 8, cursor: "pointer", fontSize: 14 }}>
                        <input
                            type="checkbox"
                            checked={autoSwitch}
                            onChange={(e) => setAutoSwitch(e.target.checked)}
                        />
                        <strong>Auto-switch to active player</strong>
                    </label>
                </div>

                {game.players.length > 0 && (
                    <div style={{ padding: 12, background: "#e8f4fd", borderRadius: 8, border: "1px solid #b8daff", flex: "1 0 auto" }}>
                        <label style={{ display: "flex", alignItems: "center", gap: 8 }}>
                            <strong>Playing as:</strong>
                            <select
                                value={playerId ?? ""}
                                onChange={(e) => handlePlayerChange(e.target.value)}
                                style={{ padding: "4px 8px", fontSize: 14, borderRadius: 4, border: "1px solid #ccc" }}
                            >
                                {!playerId && <option value="">Select player...</option>}
                                {game.players.map(p => (
                                    <option key={p.id} value={p.id}>
                                        {p.id} {p.role ? `[${p.role}]` : ""}
                                        {p.id === defaultPlayerId ? " (you)" : ""}
                                    </option>
                                ))}
                            </select>
                        </label>
                    </div>
                )}

                {game.phase === "WaitForPlayerToJoin" && (
                    <div style={{ padding: 12, background: "#fff3cd", borderRadius: 8, border: "1px solid #ffeeba", flex: "1 0 auto" }}>
                        <label style={{ display: "flex", alignItems: "center", gap: 8 }}>
                            <strong>Join as:</strong>
                            <input
                                value={joinPlayerId}
                                onChange={(e) => setJoinPlayerId(e.target.value)}
                                placeholder="p2, p3..."
                                style={{ padding: "4px 8px", fontSize: 14, borderRadius: 4, border: "1px solid #ccc", width: 80 }}
                            />
                            <button
                                onClick={handleJoin}
                                disabled={joining || !joinPlayerId.trim()}
                                style={{ padding: "4px 12px", cursor: "pointer" }}
                            >
                                {joining ? "..." : "Join"}
                            </button>
                        </label>
                    </div>
                )}
            </div>

            {/* Game state info */}
            <div style={{ marginBottom: 16, padding: 12, background: "#f5f5f5", borderRadius: 8 }}>
                <div><strong>Phase:</strong> {game.phase}</div>
                <div><strong>Rule set:</strong> {game.ruleSetId}</div>
                <div><strong>Seed:</strong> {game.gameSeed}</div>
                <div><strong>Players:</strong> {game.players.map(p => `${p.id}${p.role ? ` (${p.role})` : ""}`).join(", ") || "none"}</div>
                {awaiting && (
                    <div style={{ marginTop: 4 }}>
                        <strong>Waiting for:</strong>{" "}
                        <span style={{ color: isMyTurn ? "green" : "#666" }}>
                            {awaiting.playerId} — {awaiting.prompt}
                        </span>
                    </div>
                )}
            </div>

            {/* Game-specific state */}
            <GameInfo game={game} />

            {/* Game table: current trick at top, shared zones (trump, talon, deck) at bottom */}
            <GameTable
                game={game}
                activePlayerId={playerId}
                availableCardIds={availableCardIds}
                selectedCardIds={selectedCardIds}
                onCardClick={handleCardClick}
            />

            {/* Action panel */}
            {game.allowedActions.length > 0 && (
                <div style={{
                    marginBottom: 16,
                    padding: 16,
                    background: isMyTurn ? "#fff3cd" : "#d1ecf1",
                    border: `2px solid ${isMyTurn ? "#ffc107" : "#17a2b8"}`,
                    borderRadius: 8
                }}>
                    <h3 style={{ margin: "0 0 8px 0" }}>
                        {isMyTurn ? "Your turn" : "Pending actions"}
                    </h3>

                    {/* ChooseCards — one entry per action */}
                    {chooseCardsActions.map(action => {
                        const params = action.params as unknown as ChooseCardsParams;
                        const min = params?.minCount ?? 1;
                        const max = params?.maxCount ?? 1;
                        const isActive = selectedActionId === action.id;
                        return (
                            <div key={action.id} style={{ marginBottom: 6 }}>
                                <p style={{ margin: "0 0 4px 0" }}>
                                    <strong>{actionLabel(action)}</strong>{" — "}
                                    {min === max
                                        ? `click ${min} card(s) to auto-confirm`
                                        : `select ${min}–${max} card(s) then confirm`}
                                    {params?.toZone ? ` (→ ${params.toZone})` : ""}.
                                    {action.id === "talon-selection" && chooseCardsActions.some(a => a.id === "trumpBack") &&
                                        " Aces and tens cannot be discarded in a trump game. Return the trump card to choose Misère or Slam."}
                                    {isActive && selectedCardIds.length > 0 && (
                                        <> Selected: <strong>{selectedCardIds.join(", ")}</strong></>
                                    )}
                                </p>
                                {isActive && min !== max && (
                                    <button
                                        onClick={handleConfirmCards}
                                        disabled={!canConfirmCards || loading}
                                        style={{
                                            padding: "8px 16px",
                                            background: canConfirmCards ? "#28a745" : "#ccc",
                                            color: "white",
                                            border: "none",
                                            borderRadius: 4,
                                            cursor: canConfirmCards ? "pointer" : "not-allowed"
                                        }}
                                    >
                                        Confirm ({selectedCardIds.length}/{max})
                                    </button>
                                )}
                            </div>
                        );
                    })}

                    {/* ChooseVariant */}
                    {chooseVariantActions.map(action => {
                        const variants = (action.params?.availableVariants ?? []) as string[];
                        return (
                            <div key={action.id} style={{ marginTop: 8 }}>
                                <span style={{ marginRight: 8, fontWeight: 500 }}>{actionLabel(action)}:</span>
                                <span style={{ display: "inline-flex", flexWrap: "wrap", gap: 6 }}>
                                    {variants.map(v => (
                                        <button
                                            key={v}
                                            onClick={() => dispatch({ actionId: action.id, params: { variant: v } })}
                                            disabled={loading}
                                            style={{
                                                padding: "8px 16px",
                                                background: "#007bff",
                                                color: "white",
                                                border: "none",
                                                borderRadius: 4,
                                                cursor: "pointer"
                                            }}
                                        >
                                            {variantLabel(action.id, v)}
                                        </button>
                                    ))}
                                </span>
                                {(action.id === "trump-game-declaration" || action.id === "trump-game-defense-choice") &&
                                    <p>To announce Seven, you must hold the trump seven.</p>}
                            </div>
                        );
                    })}

                    {/* ExecuteOnly */}
                    {executeOnlyActions.length > 0 && (
                        <div style={{ display: "flex", flexWrap: "wrap", gap: 8, marginTop: 8 }}>
                            {executeOnlyActions.map(action => (
                                <button
                                    key={action.id}
                                    onClick={() => dispatch({ actionId: action.id, params: {} })}
                                    disabled={loading}
                                    style={{
                                        padding: "8px 16px",
                                        background: "#6c757d",
                                        color: "white",
                                        border: "none",
                                        borderRadius: 4,
                                        cursor: "pointer"
                                    }}
                                >
                                    {actionLabel(action)}
                                </button>
                            ))}
                        </div>
                    )}

                    {/* GameSpecific — no generic UI */}
                    {gameSpecificActions.map(action => (
                        <div key={action.id} style={{ marginTop: 8, color: "#856404", background: "#fff3cd", padding: "6px 10px", borderRadius: 4 }}>
                            Action <strong>{actionLabel(action)}</strong> requires specific UI (not yet implemented).
                        </div>
                    ))}
                </div>
            )}

            {/* Refresh button and error */}
            <div style={{ display: "flex", gap: 8, marginBottom: 12 }}>
                <button onClick={loadGame} disabled={loading}>
                    {loading ? "Loading..." : "Refresh"}
                </button>
            </div>
            {error && <p style={{ color: "crimson" }}>{error}</p>}

            {/* Player's hand */}
            {playerId && (
                <div style={{ marginTop: 16 }}>
                    <h3 style={{ margin: "0 0 8px 0" }}>
                        {playerId}'s hand
                        {chooseCardsActions.length > 0 && availableCardIds.length > 0 && " (click a card to select)"}
                    </h3>
                    {(() => {
                        const trickCount = game.cards.filter(c => c.zone === `${playerId}/trickPile`).length;
                        return trickCount > 0 && (
                            <div style={{ marginBottom: 8, fontSize: 14 }}>
                                <strong>Trick pile:</strong> {trickCount} card(s)
                            </div>
                        );
                    })()}
                    {handCards.length > 0 ? (
                        <div style={{ display: "flex", flexWrap: "wrap", gap: 8, maxWidth: 720 }}>
                            {handCards.map((c, idx) => {
                                const isAvailable = c.id ? availableCardIds.includes(c.id) : false;
                                const isSelected = c.id ? selectedCardIds.includes(c.id) : false;
                                return (
                                    <CardView
                                        key={`${c.zone}-${c.index}-${idx}`}
                                        card={c}
                                        onClick={(isAvailable && c.id) ? () => handleCardClick(c.id!) : undefined}
                                        selected={isSelected}
                                        highlight={isAvailable && !isSelected}
                                    />
                                );
                            })}
                        </div>
                    ) : (
                        game.phase !== "Setup" && game.phase !== "WaitForPlayerToJoin" && (
                            <p style={{ opacity: 0.6 }}>No cards in hand yet.</p>
                        )
                    )}
                </div>
            )}

            {/* Other players' card counts */}
            {game.players.length > 1 && (
                <div style={{ marginTop: 16 }}>
                    <h4 style={{ margin: "0 0 8px 0" }}>Other players</h4>
                    {game.players
                        .filter(p => p.id !== playerId)
                        .map(p => {
                            const count = game.cards.filter(c => c.zone === `${p.id}/hand`).length;
                            const trickCount = game.cards.filter(c => c.zone === `${p.id}/trickPile`).length;
                            return (
                                <div key={p.id} style={{ marginBottom: 4 }}>
                                    {p.id} {p.role ? `[${p.role}]` : ""}: {count} card(s) in hand
                                    {trickCount > 0 && `, ${trickCount} card(s) in trick pile`}
                                </div>
                            );
                        })}
                </div>
            )}
        </div>
    );
}
