## ADDED Requirements

### Requirement: Login of a browser
`POST /api/v1/auth/session` SHALL accept the same as the password login and keep the token in a cookie that scripts cannot read, that is only sent over HTTPS and only to the host that set it. It MUST NOT return the token. `DELETE /api/v1/auth/session` SHALL revoke that token and remove the cookie, also when the token is no longer valid. Both have the rate limit of the token endpoints.

#### Scenario: Log in
- **WHEN** a browser posts the right credentials
- **THEN** the system responds 204 with the cookie, and the next request with that cookie is made as the user

#### Scenario: Log out
- **WHEN** a browser deletes its session
- **THEN** the cookie is removed, and requests with the old one respond 401

### Requirement: End of a browser login
The login of a browser SHALL end 30 days after its last `GET /api/v1/me`, also when the browser keeps the cookie longer. Tokens of the password login do not end by themselves.

#### Scenario: Long away
- **WHEN** a request has the cookie of a login that was last used 31 days ago
- **THEN** the system responds 401

#### Scenario: Regular visits
- **WHEN** a browser asks who is logged in, 29 days after the last time
- **THEN** the login lasts another 30 days

### Requirement: Requests of other sites
With the cookie, and for making or ending a browser login, any request other than `GET` or `HEAD` SHALL be refused unless the browser says that it comes from the same origin. A request with an `Authorization` header SHALL NOT use the cookie.

#### Scenario: Another host on the same domain
- **WHEN** a page of another host sends a `DELETE` and the browser adds the cookie
- **THEN** the system responds 403 and deletes nothing

## MODIFIED Requirements

### Requirement: Bearer authentication
Routes that need a caller SHALL read `Authorization: Bearer <token>`, or else the cookie of a browser login, and respond 401 when it is missing, unknown, ended or revoked. Only the SHA-256 hash of a token MUST be stored. A user MAY revoke only their own tokens.

#### Scenario: Anonymous revoke
- **WHEN** a client without a token sends `DELETE /api/v1/auth/tokens/{id}`
- **THEN** the system responds 401

#### Scenario: Anonymous catalog write
- **WHEN** a client without a token sends `PUT /api/v1/beans/{id}`
- **THEN** the system responds 401

#### Scenario: Foreign token
- **WHEN** a user revokes another user's token
- **THEN** the system responds 404
