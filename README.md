# Mariash • TypeScript + React

The active game runs on Node.js 22.13+ and npm. From the project root run **npm run init** to install locked dependencies in both packages, typecheck, run tests and build React. This refreshes both node_modules directories. Subsequent checks use **npm run verify**.

Run **npm start** for the in-memory API on 127.0.0.1 port 8080 and **npm run web** in a second terminal. Open http://localhost:5173. For browser tests install Chromium using npm exec --prefix ui/web -- playwright install chromium and run npm --prefix ui/web run test:e2e. The service trusts player IDs for local testing, has no accounts and loses state on restart. Keep it local.

- [HomeAi routing and examples](.homeai/ROUTING.md)
- [Design decision and remaining scope](docs/adr/A-015-typescript.md)
- [Historical Kotlin documentation](docs/kotlin-reference.md)

The Kotlin engine/ and server/ trees remain as an independent reference. The active engine is src/engine.ts, src/contract.ts and src/deck.ts. HTTP, long polling and WebSocket are in src/api.ts. The replay fixtures cover seeded hands, bidding, doubling and trick play, comparing the active player, offered actions, selected action options and final public game state. This is sampled equivalence, not proof for every input. With a configured Gradle environment run gradle :engine:test :server:test to check the reference.
