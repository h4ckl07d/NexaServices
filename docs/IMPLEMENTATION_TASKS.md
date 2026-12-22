# Implementation Tasks (Historical / Superseded)

This file is retained as a historical planning artifact and is **not** the current source of truth for project status or deployment.

The original phased plan assumed dual-mode (`SECURE`/`VULNERABLE`) implementation and older scaffolding steps. The project model has since changed:

- Deliberately vulnerable, self-contained Docker Compose lab
- No `APP_MODE` and no mode switching
- Docker quick start is the primary supported path
- Synthetic seed data loads automatically

## Use these docs instead

- [PROJECT_STATUS.md](PROJECT_STATUS.md) - current status snapshot and known gaps
- [DEPLOYMENT.md](DEPLOYMENT.md) - Docker architecture and operations
- [INSTRUCTOR_GUIDE.md](INSTRUCTOR_GUIDE.md) - instructor lab operation/reset/evidence guidance
- [VULNERABILITY_SCENARIOS.md](VULNERABILITY_SCENARIOS.md) - instructor-only scenario mapping
- [REQUIREMENTS.md](REQUIREMENTS.md) and [TECHNICAL_DESIGN.md](TECHNICAL_DESIGN.md) - current model summaries

## Historical note

If phase-style planning is needed again, create a new plan aligned to the current lab model and current working tree rather than reviving the old dual-mode checklist.
