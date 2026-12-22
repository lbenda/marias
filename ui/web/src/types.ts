// Engine v2 API types

export type EngineGameResponse = {
    id: string;
    ruleSetId: string;
    phase: string;
    gameSeed: number;
    players: EnginePlayerDto[];
    zones: EngineZoneDto[];
    cards: EngineCardDto[];
    awaiting: EngineAwaitingDto | null;
    pendingActions: EngineActionDto[];
    allowedActions: EngineActionDto[];
    customState: Record<string, unknown> | null;
};

export type EnginePlayerDto = {
    id: string;
    role: string | null;
};

export type EngineZoneDto = {
    path: string;
    kind: string;
    parent: string | null;
    slots?: string[] | null;
    capacity: number | null;
};

export type EngineCardDto = {
    id: string | null;
    zone: string;
    index: number;
    slot?: string | null;
    exposure: string;
    revealedTo: string[] | null;
    deckTypeId: string | null;
    suitId: string | null;
    rankId: string | null;
    backSuitId: string | null;
};

export type EngineAwaitingDto = {
    playerId: string;
    prompt: string;
    details: string | null;
};

export type EngineActionDto = {
    id: string;
    kind: string;
    interaction: string;
    params: Record<string, unknown> | null;
};

// Params for ChooseCards interaction
export type ChooseCardsParams = {
    minCount: number;
    maxCount: number;
    toZone: string;
    cardIds: string[];
    availableCardIds: string[];
};

// Params for ChooseVariant interaction
export type ChooseVariantParams = {
    availableVariants: string[];
    variant: string | null;
};

// Request types
export type EngineCreateGameRequest = {
    ruleSetId: string;
    gameSeed?: number;
    players: { id: string }[];
    viewPlayerId?: string;
};

export type EngineActionRequest = {
    variant?: string;
    cardIds?: string[];
    actionId?: string;
    kind?: string;
    params?: Record<string, unknown>;
};
