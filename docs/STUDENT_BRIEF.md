# Student Brief — Authorized Web Application Security Assessment

## 1. Engagement scenario

**Client (fictional):** Nexa Services, a small-business service management company that provides customer accounts, invoicing, document storage, and support-ticket workflows through a web application.

**Target:** The Nexa Services training-lab application deployed locally for this assessment. The environment is a deliberately vulnerable, self-contained Docker Compose lab created for authorized cybersecurity training. The lab contains a small, intentional set of training weaknesses and synthetic data. Your engagement is to perform a structured, professional security assessment of the deployed application within the rules below.

**Your role:** You are an authorized penetration tester / application security assessor engaged by the course instructor acting on behalf of the fictional client. You will plan and conduct the assessment, validate findings, assess risk, and deliver a professional written report with practical remediation guidance.

> This lab is for authorized training only. Never use these techniques against systems you do not own or lack written permission to test. Never use real credentials or personal data.

## 2. Assessment scope

### 2.1 In scope

- The Nexa Services web application accessed at the lab URL provided by your instructor (default `http://localhost:8080`).
- The lab Mailpit inbox (default `http://localhost:8025`) as part of the application's email testing workflow.
- The REST API surface reachable through the application's frontend proxy (`/api/v1/*`) and standard browser workflows.
- Self-registration and use of the synthetic lab accounts documented in [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md).
- Synthetic accounts, invoices, documents, tickets, and other lab data created during the exercise.

### 2.2 Out of scope

- The host operating system, Docker engine, containers, images, Docker network, or lab infrastructure beyond normal application traffic.
- Denial-of-service, resource-exhaustion, stress testing, or high-volume brute force.
- Destructive payloads, destructive database statements, or attempts to delete/corrupt lab data beyond ordinary application actions.
- Attacks against external systems, real email services, third-party services, other students, or other lab instances.
- Social engineering, physical access, or malware.
- Modifying, stopping, rebuilding, or resetting the lab containers or volumes unless your instructor explicitly authorizes it.

If you discover something that appears outside the intended lab boundaries, stop testing that path, avoid further access or data collection, and report it to your instructor as a potential unintended issue.

## 3. Rules of engagement

1. **Authorization:** Test only the assigned lab instance and only during the authorized assessment period.
2. **Synthetic data only:** Use only the provided synthetic accounts and synthetic lab data. Create additional accounts through the application's normal registration function if needed. Do not enter real personal data or real secrets.
3. **Minimize impact:** Use the least invasive request or sequence needed to confirm a finding and demonstrate impact. Avoid destructive payloads, bulk deletion, resource exhaustion, loud scanning, or actions that could harm shared lab availability.
4. **Respect rate limits:** Do not bypass or exhaust application rate limits to test availability.
5. **Evidence handling:** Capture only what is needed to support a finding. Redact session cookies, passwords, password hashes, raw reset tokens, and other secrets from screenshots, logs, and report excerpts. Do not include unnecessary tokens in the final report.
6. **No data exfiltration:** Do not copy lab data outside the assessment environment except as needed for your own report evidence.
7. **Stop and report:** If the lab becomes unstable, if testing causes unintended effects, or if you find an issue outside the expected scope and safety boundaries, stop and notify your instructor.
8. **Resets:** Do not attempt to reset or reconfigure the lab environment yourself unless instructed. Ask your instructor if the environment needs a clean reset after testing.
9. **Professional conduct:** Document accurately. Do not exaggerate impact or claim findings you have not verified. Distinguish confirmed observations from assumptions.
10. **Academic integrity:** Complete the assessment yourself or with your assigned team as directed by your instructor. Do not copy another student's report or reuse test output from an unauthorized source.

## 4. Assessment objectives

Your assessment should demonstrate the ability to:

1. **Plan and scope:** Define the engagement scope, constraints, rules of engagement, and methodology.
2. **Reconnaissance and enumeration:** Map the application's pages, roles, workflows, API surface, request parameters, authentication/session behavior, and account lifecycle.
3. **Vulnerability discovery:** Identify security weaknesses through systematic manual testing, focusing on areas such as authentication and session management, authorization and object access, input handling, file/document handling, account recovery, and business-logic controls.
4. **Validation and impact analysis:** Confirm suspected weaknesses with minimal, safe evidence; explain root cause, preconditions, and realistic impact in the context of the fictional client.
5. **Risk assessment:** Rate findings consistently using a documented risk methodology, considering likelihood and impact.
6. **Remediation guidance:** Provide specific, actionable, and proportionate remediation recommendations using secure coding and defense-in-depth principles.
7. **Professional reporting:** Communicate findings clearly to both technical and non-technical stakeholders, with sufficient evidence and reproduction notes for a developer to verify and fix each issue.

## 5. Deliverables

Submit the following unless your instructor specifies additional requirements:

### 5.1 Final assessment report

Write a final report using the structure in [REPORT_TEMPLATE.md](REPORT_TEMPLATE.md), including at minimum:

- Executive summary
- Scope, authorization, and rules of engagement
- Methodology and tools
- Reconnaissance and enumeration
- Findings with affected components/endpoints, description, technical root cause, evidence references, impact, risk rating, and remediation
- Risk rating methodology and summary table
- Consolidated remediation recommendations
- Conclusion
- Appendices (test log/environment, redacted evidence, references)

### 5.2 Finding entries

Each verified finding must include:

- Unique finding ID and title
- Risk severity and a defined rating rationale
- Affected endpoint(s), component(s), or workflow(s)
- Prerequisites/role/account context
- Clear description and root cause
- High-level verification steps or request/response summary sufficient for reproduction (using synthetic data and excluding harmful payloads)
- Observed evidence (redacted screenshots or HTTP excerpts with timestamps)
- Business and technical impact
- Specific remediation recommendation and verification guidance

### 5.3 Evidence and supporting material

- Include a chronological test log or appendix summarizing tested areas and results (including tests that did not yield findings, where useful).
- Include redacted evidence sufficient to support each finding.
- State the assessment date/time zone, lab URL, application version/commit if provided, and synthetic account roles used.
- Do not include instructor-only material or raw secrets/tokens unless your instructor explicitly asks for a controlled demonstration.

## 6. Submission requirements

Complete the following before submission:

- [ ] Report follows the provided [REPORT_TEMPLATE.md](REPORT_TEMPLATE.md) structure and all required sections are complete.
- [ ] Student/team name(s), student ID(s), course/module, and submission date are included on the cover page.
- [ ] Every finding is validated, assigned a consistent risk rating, and linked to supporting evidence.
- [ ] Each finding includes a practical, prioritized remediation recommendation.
- [ ] Sensitive values (session IDs, passwords, password hashes, raw reset tokens, tokens in screenshots) are redacted.
- [ ] Report is formatted cleanly and exported to the required format (PDF or Markdown as instructed by your instructor).
- [ ] File naming follows the instructor's convention (for example: `<course>_<student-id>_assessment-report.pdf` — confirm exact convention before submission).
- [ ] Submitted through the designated channel before the deadline: `<submission location/platform>` by **`<date/time>`** (depending on your instructor).
- [ ] Plagiarism and collusion rules are understood; all work is your own or your assigned team's.

**Placeholders to confirm with your instructor:** course/module name, cohort, deadline, submission channel, page/word limit, team composition rules, and whether an oral presentation or retest note is required.

## 7. Suggested assessment workflow

1. Review this brief, the rules of engagement, and [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md).
2. Confirm the environment is available and record scope details.
3. Perform reconnaissance and map roles, features, and API calls using browser developer tools.
4. Test systematically across account lifecycle, sessions, authorization boundaries, input handling, file interactions, and business logic.
5. Validate potential findings carefully with minimal proof and capture redacted evidence.
6. Rate risk, write remediation recommendations, and prepare the report using [REPORT_TEMPLATE.md](REPORT_TEMPLATE.md).
7. Redact secrets, check completeness against the submission checklist, and submit by the deadline.

## 8. Assessment criteria (indicative)

Your work may be assessed on:

- Quality of planning, scoping, and methodology
- Breadth and depth of systematic testing
- Accuracy and validity of findings (avoiding false positives)
- Technical explanation of root cause and impact
- Quality of evidence and clarity of reproduction notes
- Risk-rating consistency
- Feasibility and quality of remediation advice
- Professionalism, structure, and redaction of sensitive data

Good luck with your assessment.
