# Narackrock API deployment

Jenkins builds `main` and prepares the inactive slot on CT 102. Readiness requires PostgreSQL and the private RabbitMQ STOMP relay. Both slots share uploads, Redis, PostgreSQL and the JWT signing configuration. Web clients reconnect and refresh chat and notification state when an old connection closes.

Production slots validate the database schema at startup. Apply backward-compatible schema migrations separately before changing application data models. Keep both versions able to use the schema while they overlap.

The first rollout exposes the proxy at `10.42.1.2:18081`. Update the Cloudflare origin only after readiness succeeds. After the public endpoint returns the `X-Release-Slot` header, stream `activate-scheduler.sh` over SSH on CT 102. It drains and stops the legacy API before enabling schedulers in the selected slot. Future deployments move the scheduler slot and PostgreSQL advisory locks prevent overlapping execution of the same task.

To roll back a slot release, stream `deploy.sh` over SSH with the previous image tag after prior connections drain.
