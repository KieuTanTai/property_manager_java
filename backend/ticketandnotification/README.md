# Ticket and notification RabbitMQ flow

Ticket create and update operations publish a small JSON lifecycle event after the database transaction commits. Creating notification recipient records also publishes one `NOTIFICATION_SENT` event per recipient after commit. These messages contain IDs and type/state only; they do not include ticket or notification text or attachments.

The API publishes to the durable topic exchange `tickets.events`. Ticket routing keys are `ticket.event.created` and `ticket.event.updated`; notification deliveries use `notification.event.sent`. The durable queue `tickets.events.worker` is shared by the worker processes. Failed deliveries are attempted up to three times, then routed to the durable dead-letter queue `tickets.events.dead-queue` through `tickets.events.dlx`.

## Run RabbitMQ

From the repository root:

```powershell
docker compose -f backend/ticketandnotification/compose.yaml up -d rabbitmq
```

The development broker UI is available at `http://localhost:15672` with `myuser` / `secret` by default. The backend launcher leaves RabbitMQ credentials to the module's `application.properties`; set `RABBITMQ_USERNAME` and `RABBITMQ_PASSWORD` to override them. The API and workers read the same module configuration.

If startup reports `ACCESS_REFUSED`, the broker is reachable but rejected the configured account or its access to the `/` virtual host. The example application configuration and this Compose service use `myuser` / `secret`. If your broker uses `guest`, set those credentials in `application.properties` or the environment; RabbitMQ restricts `guest` to loopback connections, so a broker in Docker may reject a client connecting through the published host port. For that setup, create a separate RabbitMQ application user and grant it access to `/`.

## Run the API

Start `ticketandnotification` with the normal backend application command. Ensure its `application.properties` has the RabbitMQ settings from `application.properties.example`, or pass equivalent environment variables. The `spring.docker.compose.enabled` setting in the current example is false, so start the broker separately as above.

## Run multiple independent consumers

`BackendApplication` now starts two ticket event worker JVMs by default after the module APIs start. Each JVM runs the separate worker JAR, has a unique worker ID, and shares the `tickets.events.worker` queue. Set `TICKET_EVENTS_WORKER_PROCESSES` before starting the backend to change the number, for example `0` to disable workers or `3` to run three. The dedicated worker entry point enables the `worker` profile, so the API process remains a producer and does not compete for messages.

To launch workers manually instead, first package the backend, then open two terminals at the repository root and run:

```powershell
$env:TICKET_EVENTS_WORKER_ID = 'worker-1'
java -jar backend/ticketandnotification/target/ticketandnotification-0.0.1-SNAPSHOT-worker.jar
```

In the second terminal, set the ID to `worker-2` and run the same `java -jar` command. Each process is a non-HTTP worker with its own RabbitMQ connection and listener. Create or update tickets through the API and look for `TICKET_EVENT_CONSUMED worker=...`; send a notification to recipients and look for `NOTIFICATION_EVENT_CONSUMED worker=...`. RabbitMQ normally distributes queue messages among active consumers, so each event goes to one worker rather than being broadcast to both. Since workers consume messages immediately, the queue's ready-message count can return to zero quickly; use worker logs or RabbitMQ's consumer/delivery metrics to observe processing.

Failed messages are retried and then appear in `tickets.events.dead-queue`. A production deployment should replace the development broker credentials and add durable outbox publishing if ticket events must never be lost between a database commit and a broker outage.
