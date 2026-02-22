import type { EngineGameResponse } from "../../types";

export type ConnectionState =
    | "disconnected"
    | "connecting"
    | "connected-websocket"
    | "connected-longpoll"
    | "connected-shortpoll"
    | "reconnecting";

export interface TransportOptions {
    preferWebSocket?: boolean;      // default: true
    longPollTimeout?: number;       // default: 30 seconds
    shortPollInterval?: number;     // default: 2 seconds
    maxRetries?: number;            // default: 3
    onStateChange?: (state: EngineGameResponse) => void;
    onConnectionChange?: (status: ConnectionState) => void;
    onError?: (error: Error) => void;
}

export interface WebSocketMessage {
    type: "state" | "error";
    version?: number;
    data?: EngineGameResponse;
    message?: string;
}

export const DEFAULT_OPTIONS: Required<Omit<TransportOptions, "onStateChange" | "onConnectionChange" | "onError">> = {
    preferWebSocket: true,
    longPollTimeout: 30,
    shortPollInterval: 2,
    maxRetries: 3,
};
