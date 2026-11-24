Author: Ahmed Sameh

Tool and Model: Claude sonnet 5.5 

purpose: Making the use case diagram

verdict: Accepted, the AI gave a correct use case diagram for the problem and followed the instructions in the prompt


#### prompt:
``` 
<role>
You are a senior software analyst using UML.
</role>

<context>
PayLink is a bill-payment and wallet backend in Egypt. Customers pay
electricity, water and mobile bills from a wallet that has an available
balance and a held balance. Agents are shops that pay on behalf of customers
and earn a commission. A payment passes through: login, bill inquiry, fee
calculation, idempotency check, fraud and limit checks, a hold on the funds,
a call to the biller, and a notification. If the biller does not answer in
time, the payment becomes Unknown and is re-queried later. If the biller
refuses, the held funds are released back to the wallet. TopUpNet answers
asynchronously through a callback. Each night the billers send settlement
files and PayLink compares them with its own records.
</context>

<task>
Generate a PlantUML use-case diagram for the whole PayLink system.
</task>

<actors>
Primary actors (left side): Customer, Agent, Admin, Support Employee.
Secondary actors (right side): ElectroCo, AquaCo, TopUpNet (billers),
SMS/Push Provider, Scheduler (a timer that triggers background jobs).
There is no inheritance between actors. Agent is a separate actor.
NetCo is intentionally omitted (optional biller).
</actors>

<use_cases>
Exactly these 29 use cases, no others:
- Shared: Log In
- Customer: Register, View Wallet and History, Top Up Wallet,
  View Billers and Required Fields, Run Bill Inquiry, Pay Bill,
  Request Refund
- Agent: Pay Bill on Behalf of Customer, Top Up Customer Wallet with Cash
- Admin: Manage Billers and Services, Upgrade Customer to Verified,
  Edit Fees and Limits, View Daily Totals
- Support Employee: Search Payment by Reference, Block and Unblock Account,
  Approve Refund, Review Reconciliation Report
- System-level: Calculate Fee, Check Idempotency Key, Check Fraud Rules,
  Hold Funds, Send Notification, Retry Failed Notification,
  Credit Agent Commission, Refund Failed Payment,
  Re-query Unknown Payment, Receive TopUpNet Callback,
  Run Nightly Reconciliation
</use_cases>

<clarifications>
- Check Fraud Rules covers all payment checks: daily limit, minimum and
  maximum single payment, velocity (payments per minute) and blocked account.
  Do not draw these as separate use cases.
- Refund Failed Payment is automatic (the hold is released after a failure).
  Request Refund and Approve Refund are a different flow, for a payment that
  already completed. Keep them separate.
- Log In is one use case shared by the four human actors.
</clarifications>

<relationships>
Associations with primary actors:
- Customer: Register, Log In, View Wallet and History, Top Up Wallet,
  View Billers and Required Fields, Run Bill Inquiry, Pay Bill,
  Request Refund.
- Agent: Log In, Pay Bill on Behalf of Customer,
  Top Up Customer Wallet with Cash.
- Admin: Log In, Manage Billers and Services, Upgrade Customer to Verified,
  Edit Fees and Limits, View Daily Totals.
- Support Employee: Log In, Search Payment by Reference,
  Block and Unblock Account, Approve Refund, Review Reconciliation Report.

Include relationships (the base use case always runs the included one):
- Run Bill Inquiry includes Calculate Fee.
- Pay Bill includes Run Bill Inquiry, Check Idempotency Key,
  Check Fraud Rules, Hold Funds and Send Notification.
- Pay Bill on Behalf of Customer includes Pay Bill and
  Credit Agent Commission.

Extend relationships (optional behaviour that happens only on a condition):
- Refund Failed Payment extends Pay Bill (condition: biller refuses).
- Re-query Unknown Payment extends Pay Bill (condition: biller times out).
- Receive TopUpNet Callback extends Pay Bill (condition: TopUpNet answers
  asynchronously).
- Retry Failed Notification extends Send Notification (condition: delivery
  fails, up to 3 retries).

Associations with secondary actors:
- ElectroCo and AquaCo: Run Bill Inquiry, Pay Bill,
  Run Nightly Reconciliation.
- TopUpNet: Pay Bill, Receive TopUpNet Callback, Run Nightly Reconciliation.
  TopUpNet is NOT associated with Run Bill Inquiry.
- SMS/Push Provider: Send Notification, Retry Failed Notification.
- Scheduler: Run Nightly Reconciliation, Re-query Unknown Payment,
  Retry Failed Notification.
- Support Employee: Review Reconciliation Report (it shows the output of
  Run Nightly Reconciliation).
</relationships>

<constraints>
- Use only the actors and use cases listed above. Do not add others.
- Draw one system boundary rectangle named "PayLink" around all use cases.
  Actors stay outside it. Use left to right direction.
- Add a note inside the boundary: "Every balance change creates a ledger
  entry. Every money movement and admin action is written to the
  audit log."
- Keep use case names exactly as written, so they match the other diagrams.
</constraints>

<output_format>
PlantUML code only, no explanation.
</output_format>
```

----


Author: Ahmed Sameh

Tool and Model: Claude sonnet 5.5 

purpose: Writing the User stories

verdict: Accepted, User stories are correct and match the problem given in the assignment

#### prompt:
``` 
<role>
You are a senior business analyst writing requirements for a payment backend.
</role>

<context>
PayLink is a bill-payment and wallet backend in Egypt (like Fawry). Customers
pay electricity, water and mobile bills from a wallet that has an available
balance and a held balance. Every money movement creates a ledger entry, and a
balance is computed from its ledger entries, never overwritten. Basic accounts
have a 5,000 EGP daily payment limit and verified accounts 30,000 EGP; these
values are configuration, not code. Agents are shops that can top up a
customer's wallet with cash. Billers have required input fields (for example a
meter number or a phone number) and a minimum and maximum amount. All money
uses exact decimals in EGP.
</context>

<decisions>
- A customer is identified by a unique phone number.
- A new customer always starts with the basic verification level.
- An Admin upgrades a customer to verified.
- Disabled billers cannot be paid and are not shown to customers.
- Every admin action and every money movement is written to the audit log.
</decisions>

<task>
Write user stories for these requirements:
FR-1 A customer can register and has a basic verification level (Must)
FR-2 A customer can be upgraded to verified, which raises limits (Should)
FR-3 A customer can view wallet balance (available and held) and transaction
     history (Must)
FR-4 A customer can top up the wallet (simulated card or agent cash) (Must)
FR-5 Every balance change creates a ledger entry; balances are computed from
     the ledger (Must)
FR-6 An admin can add, edit and disable billers and services (Must)
FR-7 A customer can see the list of billers and the input fields each
     requires (Must)
</task>

<constraints>
- One story per FR, numbered US-1 to US-7.
- Format: "As a <role>, I want <goal>, so that <benefit>".
- 3 acceptance criteria per story in Given/When/Then, each testable with a
  concrete value, and at least one failure case per story.
- FR-5 is a system-level rule: write it as "Given any operation that changes a
  balance", not as a customer action.
- Do not invent features that are not in the list.
- Use these terms exactly: wallet, available balance, held balance, ledger
  entry, verification level.
</constraints>

<output_format>
Markdown. For each story: a heading with ID, FR and priority, the story
sentence, then the three criteria as a list.
</output_format>
```

---
