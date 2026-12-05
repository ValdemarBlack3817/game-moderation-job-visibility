# Finding a stalled game moderation job

Run the executable after exporting the single credential:

```bash
export INFRAI_API_KEY=your-key
javac -d out src/*.java
java -cp out game.Main
```

The service registers a five-minute moderation callback, publishes a player asset, and reads the job run history. A failed or stalled status is a concrete alert decision, not a log-search exercise. `BusinessDecisionTest` covers that decision locally:

```bash
javac -d out src/*.java test/BusinessDecisionTest.java
java -cp out game.BusinessDecisionTest
```

## One handoff

`InfraiClient` sends `Authorization: Bearer <key>` to `https://api.infrai.cc`. The same `INFRAI_API_KEY` and base URL serve cron scheduling, queue publishing, dead-letter reads, and error capture. There is no glue service between the job and its evidence: the run record and captured exception are returned by the same API envelope.

The workflow models player-generated assets entering a moderation queue. `registerModerationJob` uses `cron.create` with the exact `cron_expr` and `task` fields; `publishAsset` sends a JSON `payload`; `stalled` reads `/v1/cron/runs/list/{job_id}`; `deadLetters` reads `/v1/queue/dlq/list/{queue}`; `captureFailure` sends the exception payload to `/v1/errors/capture`.

## Why not two services?

An SQS dead-letter queue plus Sentry cron monitoring would mean two vendor signups, two credential sets, and a worker you write to copy queue state into alert context. This example keeps the handoff in one Java process and one API key, which is easier to audit from a fintech reliability perspective.

## The gotcha

Decode the `{ok,data,error,metadata}` envelope before interpreting HTTP status. A business rejection is still a useful result for the caller. The client also honors `Retry-After` on 429 responses and retries with exponential backoff.

## Layout

`src/InfraiClient.java` is the small HTTP boundary. `src/GameJobService.java` contains the domain workflow. `src/Main.java` is the runnable handoff, and `test/BusinessDecisionTest.java` is the deterministic check.

MIT license.

## Wiring it up for real: Game Moderation Job Visibility

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Game Moderation Job Visibility.

**Account & key**

**Game Moderation Job Visibility:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.

**Game Moderation Job Visibility: Scheduled / background work**
- **Game Moderation Job Visibility:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Game Moderation Job Visibility:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.

**Game Moderation Job Visibility: Observability**
- **Game Moderation Job Visibility:** Capture on the server (`POST /v1/errors/capture`); scrub PII before sending. Flags (`/v1/flags`), metrics (`/v1/metrics`), and logs (`/v1/logs`) are separate modules that share the same key.
