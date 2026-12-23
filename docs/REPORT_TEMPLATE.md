# Web Application Security Assessment Report

**Client:** Nexa Services (fictional training engagement)  
**Prepared by:** [Student name / Team members]  
**Student ID(s):** [ID(s)]  
**Course / Module:** [Course name and code]  
**Assessment date(s):** [Start date – end date, time zone]  
**Report date:** [Submission date]  
**Version:** [1.0]  
**Classification:** [Training / Lab — Synthetic Data]

> **Instructions:** Replace all bracketed placeholders and guidance text with your own content. Remove these instruction notes before submission. Redact passwords, session cookies/IDs, password hashes, raw reset tokens, and any other sensitive values from the report and evidence. Do not include destructive payloads or unnecessary secrets.

---

## 1. Executive Summary

### 1.1 Engagement overview

[Briefly summarize the engagement: who authorized the assessment, what was tested, when, and the target environment. Keep this understandable to non-technical readers.]

### 1.2 Overall risk assessment

[State the overall security posture using your rating scale. Summarize the number of findings by severity, e.g.: Critical X, High X, Medium X, Low X, Informational X.]

| Severity | Count |
|---|---:|
| Critical | [0] |
| High | [0] |
| Medium | [0] |
| Low | [0] |
| Informational | [0] |
| **Total** | **[0]** |

### 1.3 Key findings

[Summarize the most important findings and their business impact in plain language. Do not duplicate full technical detail here; reference finding IDs.]

- [Finding ID] — [Short title and business impact]
- [Finding ID] — [Short title and business impact]

### 1.4 Key recommendations

[Provide a short prioritized list of the most important remediation actions.]

1. [Immediate priority recommendation]
2. [Next priority recommendation]
3. [Systemic/process recommendation]

---

## 2. Scope, Authorization, and Rules of Engagement

### 2.1 Engagement authorization

[State the authorization basis for the assessment, the authorized assessment window, and the rules of engagement followed. Confirm that testing used only the assigned lab environment and synthetic data.]

### 2.2 In-scope targets

| Target | URL / Location | Notes |
|---|---|---|
| Web application | [e.g., `http://localhost:8080`] | [Lab instance identifier] |
| Application email inbox | [e.g., `http://localhost:8025`] | [Mailpit lab inbox] |
| API surface | [e.g., `/api/v1/*` via frontend proxy] | [Reachable through application origin] |
| Synthetic accounts/data | [Account roles used] | [Synthetic accounts only] |

### 2.3 Out-of-scope items

[Summarize out-of-scope systems and testing types from the student brief: host/containers/infrastructure, DoS/stress, destructive payloads, external systems, other users, social engineering, real data, etc.]

### 2.4 Assessment constraints and assumptions

- [Environment constraints, time limits, rate limits, lab reset conditions, tool restrictions]
- [Any assumptions made about the target or test data]
- [Any testing areas not covered and why]

---

## 3. Methodology

### 3.1 Approach

[Describe your overall methodology, such as a black-box or grey-box web application assessment aligned with recognized guidance (e.g., OWASP Testing Guide / PTES). Explain how testing progressed from reconnaissance through validation and reporting.]

### 3.2 Testing areas

[Outline the categories of testing performed, for example: authentication and session management, authorization and access control, input validation, file/document handling, account recovery, business logic, configuration and error handling, client-side behavior.]

### 3.3 Tools used

| Tool | Version | Purpose |
|---|---|---|
| [Browser developer tools] | [Version] | [Inspecting requests, cookies, and responses] |
| [Proxy/testing tool] | [Version] | [Intercepting and replaying requests] |
| [Other tool] | [Version] | [Purpose] |

[Note any manual testing versus automated scanning and whether tool output was manually validated.]

### 3.4 Evidence standards

[Explain how evidence was captured, timestamped, and redacted; how findings were validated to avoid false positives; and how severity was determined.]

---

## 4. Reconnaissance

### 4.1 Target overview

[Describe the application, its purpose, user roles, main workflows, and technology stack as observed within scope. State the environment/version details recorded at the start of testing.]

### 4.2 Application architecture observed

[Summarize observed client-server interactions, authentication mechanism, API structure, and notable browser storage/cookies from an externally observable perspective. Do not include secrets.]

### 4.3 Roles and workflows discovered

| Role (observed) | Access method | Main workflows observed |
|---|---|---|
| [e.g., Customer] | [Registration / seeded account] | [Invoices, documents, support tickets, profile] |
| [e.g., Support agent] | [Seeded account] | [Assigned tickets, replies, status updates] |
| [e.g., Administrator] | [Seeded account] | [Dashboard, users, tickets, documents, audit information] |

### 4.4 Attack surface summary

[List the main entry points identified: web pages, forms, API endpoints, file upload/download flows, account recovery flows, and state-changing actions.]

---

## 5. Enumeration

### 5.1 Pages and routes

| Route / Page | Authentication required | Roles observed | Notes |
|---|---|---|---|
| [Path] | [Yes/No] | [Roles] | [Purpose] |

### 5.2 API endpoints and parameters

| Method | Path | Observed role/access | Key parameters / body fields | Notes |
|---|---|---|---|---|
| [GET/POST/...] | [`/api/v1/...`] | [Role / unauthenticated] | [Parameters] | [Observations] |

### 5.3 Data and object identifiers

[Describe the types of identifiers and object references observed (e.g., UUIDs, references, document names) and any access-control expectations inferred from workflows. Do not include real secrets.]

### 5.4 Authentication and session behavior

[Record observed login/logout/session behavior, cookie attributes, token handling, password-reset workflow, and rate-limiting observations at a non-sensitive level.]

### 5.5 Enumeration notes

[Record anything else relevant to understanding the attack surface, such as error-handling behavior, content types, validation messages, CORS behavior, or file-handling constraints.]

---

## 6. Findings

> Duplicate this finding template for each validated finding. Order findings by risk severity, highest first, or provide a clear index. Use synthetic data only and redact sensitive values in all evidence.

### Finding [F-01]: [Short descriptive title]

| Attribute | Value |
|---|---|
| **Finding ID** | F-01 |
| **Severity** | [Critical / High / Medium / Low / Informational] |
| **Risk rating rationale** | [Brief link to likelihood × impact / CVSS-style justification] |
| **Category** | [e.g., Broken Access Control, Injection, Authentication/Session, Input Validation, etc.] |
| **Affected endpoint(s) / component(s)** | [Method + path or component/workflow] |
| **Affected role(s) / account context** | [Preconditions, role, synthetic account used] |
| **Status** | [Confirmed / Unconfirmed — prefer confirmed only in findings] |

#### Description

[Explain what the issue is and where it occurs in clear technical terms.]

#### Technical root cause

[Explain why the behavior occurs based on your observations, e.g., missing server-side check, unsafe query construction, weak token lifecycle. Avoid speculation presented as fact.]

#### Verification / reproduction summary

[Provide concise, safe steps that another tester or developer can follow using synthetic data to reproduce and verify the issue. Include the minimum sequence of requests/actions. Do not include destructive payloads or real secrets.]

1. [Step 1]
2. [Step 2]
3. [Step 3 — observed result]

#### Evidence

[Reference evidence items in Section 7/appendices. Include redacted request/response excerpts, status codes, timestamps, and/or screenshots.]

- [Evidence E-01: description and location]
- [Evidence E-02: description and location]

#### Impact

[Explain the technical and business impact if an attacker exploited this in the fictional client context. Include confidentiality, integrity, availability, and scope considerations as applicable. Do not exaggerate beyond what was demonstrated.]

#### Likelihood

[Explain how easily the issue could be discovered/exploited, preconditions, and any mitigating factors.]

#### Remediation

[Provide specific, actionable remediation. Include primary fix and defense-in-depth measures.]

- **Primary fix:** [Specific change]
- **Additional controls:** [Validation, logging/monitoring, least privilege, tests]
- **Verification after fix:** [What the developer should test to confirm remediation]

---

[Repeat the Finding template as needed: F-02, F-03, ...]

---

## 7. Evidence

### 7.1 Evidence index

| Evidence ID | Finding ID | Description | Timestamp | Location / Attachment |
|---|---|---|---|---|
| E-01 | [F-01] | [Redacted HTTP request/response excerpt or screenshot] | [ISO timestamp/time zone] | [Appendix/filename] |
| E-02 | [F-02] | [Description] | [Timestamp] | [Appendix/filename] |

### 7.2 Evidence handling and redaction

- [Describe how evidence was captured and stored.]
- [List redaction actions taken: session cookies, passwords, hashes, reset tokens, etc.]
- [Confirm no real personal data, real credentials, or destructive payloads are included.]

### 7.3 Selected evidence

[Insert redacted evidence here or in the appendices. Keep excerpts focused on the finding. Use placeholders such as `[REDACTED]` for sensitive values.]

---

## 8. Risk Ratings

### 8.1 Rating methodology

[Explain the risk rating method used, e.g., a 5x5 likelihood/impact matrix or CVSS v3.1/v4.0 with environmental context. Define each severity level clearly.]

| Severity | Likelihood / Exploitability | Impact | Example criteria |
|---|---|---|---|
| Critical | [Definition] | [Definition] | [Criteria] |
| High | [Definition] | [Definition] | [Criteria] |
| Medium | [Definition] | [Definition] | [Criteria] |
| Low | [Definition] | [Definition] | [Criteria] |
| Informational | [Definition] | [Definition] | [Criteria] |

### 8.2 Findings risk summary

| Finding ID | Title | Category | Severity | Business impact summary |
|---|---|---|---|---|
| F-01 | [Title] | [Category] | [Severity] | [Impact summary] |
| F-02 | [Title] | [Category] | [Severity] | [Impact summary] |

### 8.3 Rating notes

[Note any contextual factors that influenced ratings, such as lab constraints, synthetic data, authentication requirements, or bounded impact.]

---

## 9. Remediation Recommendations

### 9.1 Prioritized action plan

| Priority | Action | Findings addressed | Effort / owner suggestion |
|---|---|---|---|
| 1 | [Immediate action] | [F-01] | [Low/Medium/High] |
| 2 | [Next action] | [F-02] | [Low/Medium/High] |

### 9.2 Systemic and preventive recommendations

[Describe broader improvements beyond individual fixes, such as secure coding standards, authorization middleware/patterns, input-handling frameworks, security testing in the development lifecycle, logging/monitoring, secret management, and regression tests.]

### 9.3 Verification and retesting

[Explain how remediation should be verified, including suggested regression tests and retest scope.]

---

## 10. Conclusion

[Summarize the assessment outcome, overall risk posture, key themes across findings, and the most important next steps for the fictional client. Keep it concise and aligned with the executive summary.]

---

## 11. Appendices

### Appendix A — Assessment environment and timeline

| Item | Details |
|---|---|
| Lab URL(s) | [URLs] |
| Application version / commit (if provided) | [Version/commit] |
| Assessment dates | [Dates and time zone] |
| Synthetic accounts/roles used | [Role descriptions only; redact credentials] |
| Environment reset activity | [Any resets, if relevant] |

### Appendix B — Test log

| Timestamp | Area / endpoint | Test objective | Result / observation | Evidence ref |
|---|---|---|---|---|
| [Timestamp] | [Area] | [Objective] | [Outcome] | [E-xx] |

### Appendix C — Redacted evidence details

[Optional expanded evidence, such as additional redacted request/response excerpts or screenshots.]

### Appendix D — References

- [Methodology/reference links consulted]
- [Vendor documentation or secure coding references used for remediation guidance]

### Appendix E — Glossary

| Term | Definition |
|---|---|
| [Term] | [Definition] |

---

*End of report.*
