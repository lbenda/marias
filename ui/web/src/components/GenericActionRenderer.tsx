import React, { useEffect, useState } from "react";
import type { EngineActionDto } from "../types";

export type GenericActionRequest = {
    actionId?: string;
    kind?: string;
    params?: Record<string, unknown>;
};

export type GenericActionRendererProps = {
    actions: EngineActionDto[];
    emptyLabel?: string;
    onAction: (request: GenericActionRequest) => void;
};

function actionLabel(action: EngineActionDto): string {
    const kind = action.kind.split(":").pop() ?? action.kind;
    const label = kind.replace(/([A-Z])/g, " $1").trim();
    return label || action.id;
}

export function GenericActionRenderer({
    actions,
    emptyLabel = "Waiting for turn...",
    onAction,
}: GenericActionRendererProps) {
    const [selected, setSelected] = useState<Record<string, string[]>>({});

    useEffect(() => {
        setSelected({});
    }, [actions]);

    if (!actions.length) {
        return <p role="status">{emptyLabel}</p>;
    }

    return (
        <div style={{ display: "grid", gap: 8 }}>
            {actions.map((action) => {
                if (action.interaction === "ChooseVariant") {
                    const variants = (action.params?.availableVariants ?? []) as string[];
                    return (
                        <div key={action.id}>
                            <strong>{actionLabel(action)}</strong>
                            <div style={{ display: "flex", flexWrap: "wrap", gap: 6, marginTop: 6 }}>
                                {variants.map((variant) => (
                                    <button
                                        key={variant}
                                        type="button"
                                        onClick={() => onAction({
                                            actionId: action.id,
                                            params: { variant },
                                        })}
                                    >
                                        {variant}
                                    </button>
                                ))}
                            </div>
                        </div>
                    );
                }

                if (action.interaction === "ChooseCards") {
                    const params = action.params as {
                        availableCardIds?: string[];
                        minCount?: number;
                        maxCount?: number;
                    };
                    const cardIds = params?.availableCardIds ?? [];
                    const min = params?.minCount ?? 1;
                    const max = params?.maxCount ?? min;
                    const chosen = selected[action.id] ?? [];
                    const canConfirm = chosen.length >= min && chosen.length <= max;

                    const toggle = (cardId: string) => {
                        setSelected((current) => {
                            const previous = current[action.id] ?? [];
                            const next = previous.includes(cardId)
                                ? previous.filter((id) => id !== cardId)
                                : [...previous, cardId].slice(-max);
                            return { ...current, [action.id]: next };
                        });
                    };

                    return (
                        <div key={action.id}>
                            <strong>{actionLabel(action)}</strong>
                            <div style={{ display: "flex", flexWrap: "wrap", gap: 6, marginTop: 6 }}>
                                {cardIds.map((cardId) => (
                                    <button
                                        key={cardId}
                                        type="button"
                                        onClick={() => toggle(cardId)}
                                        aria-pressed={chosen.includes(cardId)}
                                    >
                                        {cardId}
                                    </button>
                                ))}
                            </div>
                            {canConfirm && (
                                <button
                                    type="button"
                                    onClick={() => onAction({
                                        actionId: action.id,
                                        params: { cardIds: chosen },
                                    })}
                                    style={{ marginTop: 6 }}
                                >
                                    Confirm
                                </button>
                            )}
                        </div>
                    );
                }

                return (
                    <button
                        key={action.id}
                        type="button"
                        onClick={() => onAction(
                            action.interaction === "ExecuteOnly"
                                ? { actionId: action.id, params: {} }
                                : { actionId: action.id },
                        )}
                    >
                        {actionLabel(action)}
                    </button>
                );
            })}
        </div>
    );
}
