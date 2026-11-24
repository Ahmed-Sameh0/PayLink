## US-1 (FR-1, Must): Register

As a new customer, I want to register with my phone number, so that I get a wallet and can pay bills.

Given a phone number that is not registered, when I submit valid registration details, then a customer account is created with the basic verification level and a wallet with an available balance of 0.00 EGP and a held balance of 0.00 EGP.
Given a phone number that is already registered, when I try to register with it, then the request is rejected with a "phone number already registered" error and no second account is created.
Given a registration request with a missing or invalid phone number, when I submit it, then the request is rejected with a validation error and nothing is stored.

## US-2 (FR-2, Should): Upgrade to verified

As an admin, I want to upgrade a customer to the verified level, so that the customer gets the higher daily limit.

Given a customer with the basic verification level, when I upgrade the customer, then the verification level becomes verified and the daily payment limit becomes 30,000 EGP instead of 5,000 EGP.
Given a customer who is already verified, when I upgrade the customer again, then the request is rejected as already verified and nothing changes.
Given a successful upgrade, when it completes, then an audit log entry records who made the change, when, and the old and new levels.

## US-3 (FR-3, Must): View balance and history

As a customer, I want to see my available balance, held balance and transaction history, so that I know how much I can spend and what happened to my money.

Given a wallet with 1,000.00 EGP available and a payment of 352.50 EGP in progress, when I view my wallet, then I see the available balance and the held balance as two separate amounts, matching the sum of the ledger entries for each.
Given a wallet with several ledger entries, when I view my history, then I see them newest first, each with date, type, amount and the reference of the related payment or top-up.
Given another customer's wallet, when I try to view its balance or history, then the request is rejected as unauthorized.

## US-4 (FR-4, Must): Top up the wallet

As a customer, I want to top up my wallet by simulated card or by cash at an agent, so that I have funds to pay bills.

Given a valid simulated card top-up of 500.00 EGP, when it succeeds, then one ledger entry of 500.00 EGP is created and my available balance increases by 500.00 EGP.
Given an agent receives 200.00 EGP cash from a customer, when the agent submits the top-up for that customer, then one ledger entry of 200.00 EGP is created for the customer's wallet and the top-up is linked to the agent.
Given a top-up that fails (for example a declined simulated card) or an amount of 0 or less, when the request is processed, then it is rejected, no ledger entry is created and the balance is unchanged.

## US-5 (FR-5, Must): Ledger entries for every balance change

As the system, I want every balance change recorded as a ledger entry, so that balances are always provable and never overwritten.

Given any operation that changes a balance (top-up, hold, charge, release, refund, fee or commission), when it completes, then at least one ledger entry exists with amount, type, wallet, related reference and timestamp.
Given any wallet, when its balance is calculated, then the available and held balances each equal the sum of that wallet's ledger entries, and no code path updates a balance without a ledger entry.
Given an operation that fails halfway, when it is rolled back, then no partial ledger entries remain and the sum of the entries is unchanged.

## US-6 (FR-6, Must): Manage billers and services

As an admin, I want to add, edit and disable billers and their services, so that the catalog stays correct without changing the code.

Given valid details (biller name, service type, required input fields, minimum and maximum amount), when I add a biller service, then it is saved as active and appears in the catalog.
Given an active biller, when I disable it, then it is hidden from customers and any payment to it is rejected with a "biller disabled" reason, while the payment history stays unchanged.
Given a request with a minimum amount greater than the maximum amount, or a duplicate biller name, when I submit it, then it is rejected with a validation error, and every successful add, edit or disable is written to the audit log.

## US-7 (FR-7, Must): See billers and required fields

As a customer, I want to see the list of billers and the input fields each requires, so that I know what to enter before paying.

Given active billers and services, when I open the biller list, then I see each biller with its service type and required fields (for example "meter number" for electricity, "phone number" for mobile top-up).
Given a biller that has been disabled, when I open the biller list, then it does not appear.
Given a biller that does not exist or is disabled, when I request its required fields directly, then the request is rejected with a "not found" error.