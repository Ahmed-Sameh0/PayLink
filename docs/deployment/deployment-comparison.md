# Deployment Comparison

**Required comparison:** the team's local deployment against two cloud options, considering cost, scaling and risk. This document compares local Docker Compose, a cloud virtual machine, and a managed container service.

| Criterion | Local Docker Compose | Cloud VM | Managed container service |
|---|---|---|---|
| Cost | Lowest direct cost when using existing team hardware; hidden cost is machine availability and maintenance | Predictable monthly compute/storage/network cost; team pays while instance is running | Often usage-based; may cost more for always-on workloads and supporting managed services |
| Scaling | Single host; manual vertical scaling; limited capacity | Vertical resize or manual multi-instance/load-balancer setup | Usually supports horizontal scaling and managed rollout, depending on provider |
| Availability | Depends on laptop/team network/power; not suitable as production HA | Depends on VM zone, backups and team-operated recovery | Provider-managed infrastructure and options for multi-zone deployment; service configuration still matters |
| Operational work | Team manages Docker, DB volume, secrets, updates and backups | Team manages OS patching, firewall, TLS, monitoring, backups and deployment | Less host maintenance, but team manages images, secrets, networking, health probes and service config |
| Risk | Machine unavailable; data volume loss; local secrets/config drift | Misconfiguration, exposed ports, missed patches, single-VM failure | Vendor coupling, service limits, unexpected usage cost, platform-specific configuration |
| Rollback | Re-run previous known-good image/tag with previous config; verify DB compatibility | Deploy previous image/tag; ensure migrations remain backward compatible | Use previous revision/image and platform rollout/rollback feature |

## Recommendation

For the course demonstration, Docker Compose is the simplest reproducible local deployment and aligns with the brief's clean-clone requirement. A cloud VM is the closest conceptual extension with moderate operational responsibility. A managed container service offers easier scaling and rollout but introduces platform-specific configuration and potentially higher cost.

## Rollback procedure

1. Identify the last known-good Git tag and container image digest.
2. Stop or roll back the application container to that image.
3. Keep the database volume and already-applied Flyway migrations intact.
4. Confirm that the old application version is compatible with the current schema. If not, use an explicitly designed backward-compatible migration strategy; never edit an applied migration to force rollback.
5. Start the previous version and check `/actuator/health`.
6. Run a smoke test for account lookup and a safe mock-biller inquiry.
7. Record the tag, image digest, health-check output, and smoke-test result.

## Evidence required

The comparison above is a design comparison, not proof of a deployment. Attach the actual Compose deployment log, health-check result, rollback run, and the chosen previous image/tag to the final submission.
