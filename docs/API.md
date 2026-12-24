# Mariash Game Engine REST API

## Base URL
```
http://localhost:8080
```

## Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/health` | Health check |
| POST | `/engine/games` | Create game (engine v2) |
| GET | `/engine/games/{id}` | Get engine game state (masked by player visibility) |
| POST | `/engine/games/{id}/actions` | Dispatch engine action (generic) |
| DELETE | `/engine/games/{id}` | Delete engine game |
| POST | `/games` | Create game |
| GET | `/games` | List games |
| GET | `/games/{id}` | Get game state (optional `?playerId={id}` for possible actions) |
| DELETE | `/games/{id}` | Delete game |
| POST | `/games/{id}/actions` | Dispatch action |
| GET | `/games/{id}/players/{playerId}/hand` | Get player's hand (in deal/custom order) |
| PUT | `/games/{id}/players/{playerId}/hand` | Reorder player's hand |
| GET | `/games/{id}/talon?playerId={id}` | Get talon (declarer only) |
| GET | `/games/{id}/bidding` | Get bidding state |
| GET | `/games/{id}/decision` | Get decision state |
| POST | `/games/{id}/decision` | Submit chooser decision |
| GET | `/games/{id}/events` | Polling endpoint for real-time updates |
| WS | `/games/{id}/ws` | WebSocket endpoint for real-time updates |

## Game Flow

```
WAITING_FOR_PLAYERS → DEALING → BIDDING → TALON_EXCHANGE → TRUMP_SELECTION → PLAYING → SCORING
```

### Two-Phase Dealing

When `twoPhase: true` (default), dealing pauses after the chooser (player after dealer) receives 7 cards.
The chooser can then:
- Select trump early with `choosetrump` action → becomes declarer, skips bidding
- Pass with `chooserpass` action → proceeds to normal bidding

```
DEALING (Phase A) → [chooser has 7 cards] → WAITING_FOR_TRUMP → [chooser decision] → DEALING (Phase B) → ...
```

## Engine v2 (Generic Rule Engine)

This API exposes the new rule engine (`cz.lbenda.games.engine.model.GameState`) and is designed to be ruleset-agnostic.
All actions are represented generically, and clients should rely on `allowedActions` from the state to drive UI.

### Create Engine Game

```http
POST /engine/games
Content-Type: application/json

{
  "ruleSetId": "marias:three-player:v1",
  "gameSeed": 1234,
  "players": [
    {"id": "p1"}
  ],
  "viewPlayerId": "p1"
}
```

Response: `EngineGameResponse` with masked cards based on `viewPlayerId`.
The `players` array seeds `expectedPlayers` in the game state. Only the first id is auto-joined on create.

### Get Engine Game State

```http
GET /engine/games/{id}?playerId={playerId}
```

Cards are masked by visibility:
- If the player can see the card (`FaceUp` or `RevealedTo`), full card info is included.
- Otherwise only `backSuitId` is returned; suit/rank are null.

### Dispatch Engine Action

Use `allowedActions` as the source of truth. Prefer `actionId` to avoid client-side action construction.

```http
POST /engine/games/{id}/actions
Content-Type: application/json

{"actionId": "cut-MIDDLE", "playerId": "p3"}
```

Generic action construction is supported for common actions:

```http
POST /engine/games/{id}/actions
Content-Type: application/json

{
  "kind": "mariash:binding",
  "playerId": "p2",
  "variant": "TRUMP_GAME"
}
```

The active TypeScript runtime receives actions at
`POST /engine/games/{id}/players/{player}/actions`. An unavailable action returns
HTTP 400 with an `error` field. During a chosen-game Seven declaration, the
acting player who does not hold the trump seven receives
`{"error":"Cannot announce Seven without holding the trump seven"}`.
Other players' invalid requests receive the generic error. Rejection leaves the
game state and version intact.

### EngineGameResponse Shape

Key fields:
- `players`, `zones`, `cards`, `pendingActions`, `allowedActions`, `awaiting`
- `allowedActions` is filtered to the requesting player (`playerId`)
- `cards` are masked per visibility

### Engine Action Fields

`EngineActionRequest` accepts:
- `actionId` (preferred)
- `kind`, `playerId`, `variant`, `cardIds`, `zone`, `toZone`, `displayName`

## Create Game

```http
POST /games
Content-Type: application/json

{"playerId": "p1", "playerName": "Alice"}
```

### Get Game State

```http
GET /games/{id}?playerId={playerId}
```

Returns the full state of the game. If `playerId` is provided, includes `possibleActions` for that player.

Response:
```json
{
  "gameId": "game-123",
  "version": 5,
  "phase": "PLAYING",
  "players": [
    {"playerId": "p1", "name": "Alice", "cardCount": 10, "points": 20, "isDealer": true},
    ...
  ],
  "currentPlayerId": "p2",
  "dealerId": "p1",
  "trump": "HEARTS",
  "trumpCard": {"suit": "HEARTS", "rank": "ACE"},
  "gameType": "GAME",
  "declarerId": "p2",
  "dealing": {
    "phase": "COMPLETE",
    "chooserId": "p2",
    "pendingCardsCount": 0,
    "isWaitingForChooser": false
  },
  "trick": {
    "cards": [
      {"playerId": "p1", "card": {"suit": "HEARTS", "rank": "TEN"}}
    ],
    "leadPlayerId": "p1"
  },
  "tricksPlayed": 3,
  "roundNumber": 1,
  "error": null,
  "possibleActions": [
    {"type": "play", "playerId": "p2", "card": {"suit": "HEARTS", "rank": "KING"}},
    {"type": "leave", "playerId": "p2"}
  ]
}
```

## Actions

All actions are sent to `POST /games/{id}/actions` with body `{"action": {...}}`.

### Join
```json
{"type": "join", "playerId": "p2", "playerName": "Bob"}
```

### Leave
```json
{"type": "leave", "playerId": "p2"}
```

### Start
```json
{"type": "start", "playerId": "p1"}
```

### Deal
```json
{"type": "deal", "playerId": "p1", "twoPhase": true}
```
- `twoPhase` (optional, default: `true`): Enable two-phase dealing with pause for trump selection

### Choose Trump (during dealing pause)
```json
{"type": "choosetrump", "playerId": "p2", "card": {"suit": "HEARTS", "rank": "ACE"}}
```
Chooser places a specific card from their hand to declare trump. The card's suit becomes trump.
Only valid when `dealing.isWaitingForChooser` is `true`. Makes chooser the declarer.

The `trumpCard` is then visible to all players in the game state response.

### Chooser Pass (during dealing pause)
```json
{"type": "chooserpass", "playerId": "p2"}
```
Only valid when `dealing.isWaitingForChooser` is `true`. Proceeds to normal bidding.

### Bid
```json
{"type": "bid", "playerId": "p2", "gameType": "GAME"}
```
Game types: `GAME`, `SEVEN`, `HUNDRED`, `HUNDRED_SEVEN`, `MISERE`, `SLAM`, `TWO_SEVENS`

### Pass
```json
{"type": "pass", "playerId": "p3"}
```

### Exchange Talon
```json
{"type": "exchange", "playerId": "p2", "cardsToDiscard": [
  {"suit": "SPADES", "rank": "SEVEN"},
  {"suit": "DIAMONDS", "rank": "EIGHT"}
]}
```

### Select Trump
```json
{"type": "trump", "playerId": "p2", "trump": "HEARTS"}
```

### Play Card
```json
{"type": "play", "playerId": "p2", "card": {"suit": "HEARTS", "rank": "ACE"}}
```

### Declare Marriage
```json
{"type": "marriage", "playerId": "p2", "suit": "HEARTS"}
```

### New Round
```json
{"type": "newround", "playerId": "p1"}
```

### Reorder Hand
```json
{"type": "reorderhand", "playerId": "p1", "cards": [
  {"suit": "HEARTS", "rank": "ACE"},
  {"suit": "SPADES", "rank": "KING"},
  ...
]}
```
Cards must match current hand exactly (same cards, different order).

## Hand Management

### Get Hand
```http
GET /games/{id}/players/{playerId}/hand
```
Returns hand in current order (deal order initially, or custom order if reordered).

Response:
```json
{
  "hand": [{"suit": "HEARTS", "rank": "ACE"}, ...],
  "validCards": [{"suit": "HEARTS", "rank": "ACE"}, ...]
}
```

### Reorder Hand
```http
PUT /games/{id}/players/{playerId}/hand
Content-Type: application/json

{"cards": [
  {"suit": "SPADES", "rank": "KING"},
  {"suit": "HEARTS", "rank": "ACE"},
  ...
]}
```
Cards must match current hand exactly. Returns error if cards don't match.

Response (success): Same as GET hand
Response (error): `{"error": "Cards don't match current hand"}`

## Decision Endpoint

The decision endpoint provides a cleaner API for the chooser decision during two-phase dealing.

### Get Decision State
```http
GET /games/{id}/decision
```

Response:
```json
{
  "hasDecision": true,
  "playerId": "p2",
  "availableDecisions": ["SELECT_TRUMP", "PASS"],
  "mandatory": true,
  "pendingCardsCount": 25,
  "trumpCard": null
}
```

- `hasDecision`: Whether a decision is pending
- `playerId`: Player who must make the decision
- `availableDecisions`: `SELECT_TRUMP`, `PASS`, or `TAKE_TALON`
- `mandatory`: Whether decision must be made now
- `pendingCardsCount`: Cards remaining to deal
- `trumpCard`: Revealed trump card (null until revealed)

### Submit Decision
```http
POST /games/{id}/decision
Content-Type: application/json

{
  "playerId": "p2",
  "decisionType": "SELECT_TRUMP",
  "card": {"suit": "HEARTS", "rank": "ACE"}
}
```

- For `SELECT_TRUMP`: `card` is required (the card placed for trump)
- For `PASS`: no additional fields needed

Response: Full game state (same as `/games/{id}?playerId={playerId}`)

## Card Reference

### Suits
`SPADES` ♠, `CLUBS` ♣, `DIAMONDS` ♦, `HEARTS` ♥

### Ranks (32-card deck)
| Rank | Symbol | Points | Strength |
|------|--------|--------|----------|
| SEVEN | 7 | 0 | 1 |
| EIGHT | 8 | 0 | 2 |
| NINE | 9 | 0 | 3 |
| TEN | 10 | 10 | 4 |
| JACK | J | 2 | 5 |
| QUEEN | Q | 3 | 6 |
| KING | K | 4 | 7 |
| ACE | A | 11 | 8 |

Total deck points: 120

## Game Types

| Code | Description |
|------|-------------|
| GAME | Declarer needs >50 points |
| SEVEN | Win last trick with 7 of trumps |
| HUNDRED | Declarer needs 100+ points |
| HUNDRED_SEVEN | Combined Hundred and Seven |
| MISERE | Declarer must not win any trick |
| SLAM | Declarer must win all tricks |
| TWO_SEVENS | Control both trump 7s |

## Real-time Updates

Two methods for receiving real-time game state updates:

### Polling Endpoint

```http
GET /games/{id}/events
```

**Request headers:**
| Header | Required | Description |
|--------|----------|-------------|
| `If-None-Match` | No | Version client has (e.g., `v5`) |
| `Prefer` | No | `wait={seconds}` for long polling |
| `Cache-Control` | No | Should be `no-cache` |

**Responses:**
- `200 OK` + game state + `ETag: v{version}` — new data available
- `304 Not Modified` + `ETag: v{version}` — no changes since client's version

**Examples:**

Short polling (immediate response):
```http
GET /games/{id}/events
If-None-Match: v5
```

Long polling (wait up to 30s for changes):
```http
GET /games/{id}/events
If-None-Match: v5
Prefer: wait=30
```

### WebSocket Endpoint

```
ws://host/games/{id}/ws
```

**Server → Client messages:**
```json
{"type": "state", "version": 6, "data": {/* GameResponse */}}
```
```json
{"type": "error", "message": "Game not found"}
```

**Behavior:**
1. On connect: validates game exists, sends current state
2. On state change: broadcasts new state to all connected clients
3. On error: sends error message and closes connection

## Running

```bash
./gradlew :server:run
```
Server starts on port 8080.
