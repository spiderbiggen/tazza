# Spec Delta

## ADDED Requirements

### Requirement: Credentials of the first admin
A blank `TAZZA_ADMIN_USERNAME` or `TAZZA_ADMIN_PASSWORD` SHALL count as not set, and then no admin is made. A user MUST NOT be created with a blank username or password.

#### Scenario: Blank settings
- **WHEN** the API starts without users, and both settings are there but empty
- **THEN** it serves requests, and there is still no user

### Requirement: Proxies that name the client
When `TAZZA_TRUSTED_PROXIES` has addresses or networks, the configured address header SHALL count only for requests that came from one of them. Where a request came from is the last address in `X-Forwarded-For`, or else that of the connection. Other requests SHALL count for the address where they came from. The API MUST NOT start when the setting cannot be read.

#### Scenario: Login around the tunnel
- **WHEN** only the tunnel is trusted, and a client on the home network sends a different `CF-Connecting-IP` with each login
- **THEN** all of them count for the address of that client

#### Scenario: Login through the tunnel
- **WHEN** only the tunnel is trusted, and it passes on logins of two clients
- **THEN** each counts for the address in the header
