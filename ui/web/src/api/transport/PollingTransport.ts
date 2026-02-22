import type { EngineGameResponse } from "../../types";

export class PollingTransport {
    private version: number | null = null;
    private abortController: AbortController | null = null;

    constructor(private baseUrl: string = "") {}

    /**
     * Poll for game state changes.
     * @param gameId Game ID to poll
     * @param longPoll Whether to use long polling (with Prefer header)
     * @param timeout Long poll timeout in seconds
     * @param playerId Player ID to get possible actions and filter visibility
     * @returns Game state if changed, null if no changes (304)
     */
    async poll(
        gameId: string,
        longPoll: boolean = false,
        timeout: number = 30,
        playerId: string
    ): Promise<EngineGameResponse | null> {
        const headers: Record<string, string> = {
            "Cache-Control": "no-cache",
        };

        if (this.version !== null) {
            headers["If-None-Match"] = `v${this.version}`;
        }

        if (longPoll) {
            headers["Prefer"] = `wait=${timeout}`;
        }

        this.abortController = new AbortController();

        try {
            const response = await fetch(
                `${this.baseUrl}/engine/games/${gameId}/players/${playerId}/events`,
                {
                    headers,
                    signal: this.abortController.signal,
                }
            );

            if (response.status === 304) {
                return null; // No changes
            }

            if (response.status === 404) {
                throw new Error("Game not found");
            }

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }

            const state = await response.json() as EngineGameResponse;
            // Track version from ETag header (format: "v123" or v123)
            const etag = response.headers.get("ETag") ?? response.headers.get("etag");
            if (etag) {
                const cleaned = etag.replace(/^"|"$/g, "").replace(/^v/, "");
                const n = parseInt(cleaned, 10);
                if (!isNaN(n)) this.version = n;
            }
            return state;
        } finally {
            this.abortController = null;
        }
    }

    /**
     * Abort any pending poll request.
     */
    abort(): void {
        this.abortController?.abort();
        this.abortController = null;
    }

    /**
     * Reset version tracking (e.g., on reconnect).
     */
    reset(): void {
        this.version = null;
    }
}
