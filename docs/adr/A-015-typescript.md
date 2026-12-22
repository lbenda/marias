# A-015 · TypeScript runtime

The active runtime uses strict TypeScript for the deterministic engine, Fastify service and existing React client. The API types in ui/web/src/types.ts are shared through type-only imports. The service supplies IDs and seeds. Each game processes a validated command synchronously before publishing a versioned state. No persistence or model call is required by gameplay.

Retain Kotlin as a differential oracle while migrating. ReferenceTest produces 17 deterministic traces and compares the fixture unless REGENERATE_REPLAY=1 is explicitly supplied. Run the TypeScript tests after any deliberate change to the fixture and review the diff. This decision supersedes Kotlin-only constraints on this branch. Existing rules for SLAM and MISERE stop at Scoring. This migration adds no payouts for those games.

Keep npm and the existing frontend layout to reuse the UI lockfile. Use node:test for portable checks on both workers.
