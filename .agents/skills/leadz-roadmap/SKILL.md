---
name: leadz-roadmap
description: Use when planning Leadz product direction, prioritizing roadmap work, scoping dashboard/automation/reporting features, or discussing PriceZ-to-Leadz integration.
---

# Leadz Roadmap

Use this skill for product planning and roadmap decisions.

## Current State

Leadz is a backend MVP with:

- multi-tenant tenant/admin model
- JWT-based admin authentication
- WhatsApp webhook ingestion with signature validation
- RabbitMQ-based async processing
- Redis-backed rate limiting
- idempotent lead processing
- keyword-based automation rules
- outbound WhatsApp message sending
- lead listing and timeline APIs

Known limitations:

- no operator dashboard yet
- simple keyword-matching rule engine
- small action set
- no reporting/analytics layer
- no embedded onboarding flow
- no productized handoff from PriceZ

## Product Direction

Leadz should become a focused WhatsApp automation product for small and medium sellers that need faster lead response, automatic qualification, quote and offer delivery, follow-up flows, and basic pipeline visibility.

Do not turn Leadz into a generic CRM too early.

## Roadmap Priority

1. Productize the core.
   - Build CRM dashboard in Quasar/Vue.
   - Add login, tenant settings, and rule management UI.
   - Add lead inbox and lead timeline UI.
   - Surface WhatsApp connection and tenant phone number configuration.
   - Expose queue, retry, and DLQ visibility.
   - Improve rule validation and error messages.

2. Make automations more valuable.
   - Add template-based message actions.
   - Add delayed follow-up actions.
   - Add lead tagging.
   - Add richer rule conditions.
   - Add rule testing/simulation.
   - Add lead status workflows.

3. Add reporting and operational trust.
   - Delivery and reply reporting.
   - Lead funnel metrics.
   - Rule-level conversion metrics.
   - Failed-send visibility.
   - Outbound provider message ID persistence.
   - Audit logs.
   - Stronger admin security controls.

4. Add onboarding and growth features.
   - Embedded WhatsApp onboarding.
   - Self-serve trial/onboarding path.
   - Plan limits and billing hooks.
   - Scheduler producer for delayed workflows.
   - n8n integration.
   - Multi-channel only after WhatsApp is solid.

## Backend Priorities

Prioritize:

1. Persist real outbound provider message IDs.
2. Expand rule actions beyond send-message and change-status.
3. Improve webhook event handling beyond the first simple text message.
4. Add visibility around retries, DLQ, and send failures.
5. Harden rate-limiter and tenant-facing error behavior.

## PriceZ To Leadz Strategy

PriceZ should be a top-of-funnel entry point, not a hard product merge.

Product roles:

- `PriceZ` helps sellers make pricing decisions.
- `Leadz` helps sellers automate WhatsApp follow-up and lead handling.

Do:

- Use PriceZ results as entry points into WhatsApp workflows.
- Keep Leadz as the deeper automation product.
- Make the handoff contextual and useful.

Do not:

- Clutter PriceZ with generic Leadz banners.
- Force Leadz signup in the middle of calculator flows.
- Tightly couple the products too early.

Best initial integration:

1. Add WhatsApp-ready share/copy outputs in PriceZ result pages.
2. Add contextual Leadz CTA only on result screens.
3. Create a small landing page explaining Leadz value for PriceZ users.

Later handoff data can include:

- `tool`
- `platform`
- `price`
- `profit`
- `margin`

Build structured handoff only after Leadz has a usable dashboard and PriceZ proves qualified seller traffic.
