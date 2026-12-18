# PayLink

The API issues short-lived bearer tokens from `POST /api/accounts/login`. Set
`PAYLINK_SECURITY_TOKEN_SECRET` to a secret of at least 32 bytes before starting
the application. Send the returned `accessToken` as `Authorization: Bearer <token>`
to protected endpoints. Customer registration and login, health checks, API docs,
and biller callbacks do not use account bearer tokens. Configure
`PAYLINK_TOPUPNET_CALLBACK_SECRET` to a separate secret of at least 32 bytes; the
TopUpNet callback is validated using its dedicated secret header. Roles are loaded
from the account store on each request, so changing an account role invalidates its
old token. To provision the initial administrator, set
`PAYLINK_BOOTSTRAP_ADMIN_PHONE` and `PAYLINK_BOOTSTRAP_ADMIN_PASSWORD` (minimum
eight characters); the account is created only when that phone is not already
registered, and the password is never reset on subsequent starts. Generate the
signing secrets with a cryptographically secure random generator (for example,
`openssl rand -base64 48`) and do not reuse them.
