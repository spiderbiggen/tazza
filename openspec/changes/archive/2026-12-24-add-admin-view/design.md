# Design

## Decisions

### The same screens with other links

The catalog and its forms are those of the app. The admin view gives them no way to add a bag or gear, and a bean opens its form instead of the screen with brews. So a new field in a form is there for both.

### The check is for clarity, the API is what protects

The page asks the API who is logged in, and shows a message to a user who is not an admin. That keeps people from a tool that would refuse most of what they do. It is no protection: the API checks each change, as it does for the app.

### Served by nginx

The page is static files, and not every proxy can serve those. The image is nginx without root rights. It compresses the files ahead, since they are 15 MB of WebAssembly, and lets browsers keep the ones that have a hash in their name.

It has to be at the same host as the API, so there is no need for CORS. The API has the paths below `/v1/`, and the page has the others.

A content security policy allows only scripts and requests of that host, and the worker that decodes photos, which the page makes itself. The page has a password field, so a script from elsewhere must never run in it.
