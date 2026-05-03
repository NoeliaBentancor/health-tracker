# ADR-004: Authentication is Out of Scope

**Status:** Accepted  
**Date:** 2026-05-03

## Context

Both services expose REST endpoints that could receive data from arbitrary callers.

## Decision

Authentication is **not implemented** in this project. The assumption is that both services run behind an API gateway or ingress controller (e.g., Kong, AWS API Gateway, nginx) that handles authentication and forwards authenticated requests downstream.

## Consequences

- No Spring Security dependency in either service.
- Endpoints are open — do not expose them directly to the internet without an auth layer.
- CORS is configurable via `health.cors.allowed-origins` to restrict browser-based access.
- A future ADR should document the chosen auth strategy (e.g., OAuth2 JWT resource server via Spring Security).
