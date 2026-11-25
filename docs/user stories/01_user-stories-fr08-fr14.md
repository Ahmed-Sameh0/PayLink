## User Stories: FR-8 to FR-14

Author: Adham

### FR-8 — Bill Inquiry
**Priority:** Must
**User Story:** As a customer, I want to run a bill inquiry and see the bill amount, service fee, and total amount before paying, so that I can review the full cost before confirming payment.

**Acceptance Criteria:**
1. **Given** I have selected a supported biller and provided the required bill information.
   **When** I request a bill inquiry.
   **Then** The system retrieves the amount due from the biller and displays the bill amount, applicable fee, and total before payment.
2. **Given** The biller cannot provide a valid inquiry result or returns an error.
   **When** I request a bill inquiry.
   **Then** The system informs me that the inquiry could not be completed and does not present an unverified amount as payable.

### FR-9 — Pay a Bill from Wallet
**Priority:** Must
**User Story:** As a customer, I want to pay an inquired bill using my wallet, so that the bill can be paid without using another payment method.

**Acceptance Criteria:**
1. **Given** I have a valid bill inquiry and sufficient available wallet funds for the total amount.
   **When** I confirm the payment.
   **Then** The system processes the payment using the payment lifecycle and the biller integration, and returns the resulting payment status.
2. **Given** My available wallet funds are insufficient for the total amount.
   **When** I confirm the payment.
   **Then** The payment is rejected and no biller payment is submitted.

### FR-10 — Idempotent Payment Request
**Priority:** Must
**User Story:** As a customer, I want a repeated request with the same idempotency key to return the original result, so that a retry does not create a duplicate payment or charge.

**Acceptance Criteria:**
1. **Given** A payment request with an idempotency key has already been processed.
   **When** The same request is submitted again with the same key.
   **Then** The system returns the original payment result and does not create another payment or charge.
2. **Given** An idempotency key has already been used with different payment details.
   **When** A request with that key and different details is submitted.
   **Then** The system rejects the conflicting request rather than treating it as a new payment.

### FR-11 — Enforce the Payment Lifecycle
**Priority:** Must
**User Story:** As the system, I want every payment to follow only the lifecycle transitions defined in the project specification, so that payment states remain valid and consistent.

**Acceptance Criteria:**
1. **Given** A payment is Initiated and the required checks pass with sufficient funds.
   **When** The system reserves the funds and submits the payment to the biller.
   **Then** The payment follows the permitted transitions Initiated → FundsHeld → SentToBiller.
2. **Given** The biller confirms success or failure, or the response times out.
   **When** The system processes the result.
   **Then** The payment moves only to the permitted resulting state: Completed, Failed, or Unknown, as applicable.
3. **Given** A payment is in a final state (Completed, Rejected, or Refunded).
   **When** A request attempts an invalid state transition.
   **Then** The system does not perform the unauthorized transition.

### FR-12 — Hold and Release Wallet Funds
**Priority:** Must
**User Story:** As the system, I want to hold funds before calling the biller and release the hold when the payment is confirmed as failed, so that reserved money is not spent elsewhere and failed payments do not keep funds unavailable.

**Acceptance Criteria:**
1. **Given** A payment passes the required checks and the wallet has sufficient available funds.
   **When** The system is about to call the biller.
   **Then** The required payment amount is held before the biller is called.
2. **Given** The biller definitively refuses the payment.
   **When** The system marks the payment as Failed.
   **Then** The held funds are released and become available again.
3. **Given** The biller response times out and the payment becomes Unknown.
   **When** The system handles the timeout.
   **Then** The hold remains in place until the system can determine the final outcome; it is not automatically refunded.

### FR-13 — Handle Payment Timeout and Re-query
**Priority:** Must
**User Story:** As the system, I want a payment that times out to become Unknown and be re-queried according to the retry rules, so that an uncertain biller outcome is resolved without prematurely returning funds.

**Acceptance Criteria:**
1. **Given** A live biller has not responded within the 10-second timeout.
   **When** The timeout is reached.
   **Then** The payment becomes Unknown and the held funds remain held.
2. **Given** A payment is Unknown and has not yet been resolved.
   **When** A scheduled retry becomes due.
   **Then** The system re-queries according to the retry schedule: after 1, 5, and 15 minutes, up to three retries.
3. **Given** The retry attempts do not establish the outcome.
   **When** The retry limit is reached.
   **Then** The payment remains unresolved for reconciliation; the system does not automatically release the hold merely because retries were exhausted.

### FR-14 — Process Asynchronous Biller Callbacks
**Priority:** Must
**User Story:** As the system, I want to accept asynchronous callbacks from TopUpNet and ignore duplicate callbacks, so that the final payment result is recorded once.

**Acceptance Criteria:**
1. **Given** A TopUpNet payment has been accepted and is awaiting its final result.
   **When** A valid success or failure callback is received.
   **Then** The system processes the callback and updates the payment through a permitted lifecycle transition.
2. **Given** A callback for the same payment and outcome has already been processed.
   **When** The same callback is received again.
   **Then** The duplicate callback is ignored and does not cause a second completion, charge, or refund.
