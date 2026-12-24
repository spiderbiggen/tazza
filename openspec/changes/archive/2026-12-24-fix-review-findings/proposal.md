# Proposal

## Why

A review of everything since the last release found problems. The worst are: a server that starts without the settings for the first admin gets one with a blank name and password, edits that wait on the device are lost when a proxy limits requests, and correcting an old brew changes its gear when that was deleted since.

## What Changes

- Blank settings for the first admin count as not set, and no user can have a blank name or password.
- An edit or photo that waits on the device keeps waiting when there are too many requests, or when something in front of the API refuses it.
- A stored brew can keep its grinder, bag, brewer and method after they were deleted. The form shows them as deleted. The setting on a deleted grinder stays as it was.
- The API can be told which proxies may name the address of the client.
- Less work for the database: a sync reads all references at once, a recipe reads only its own brewer and grinders, and the last use of a token is stored at most once a minute.

## Capabilities

### Modified Capabilities

- `auth`: the first admin, and whose address counts.
- `brews`: what a corrected brew may keep.
- `brew-logging`: correcting a brew with deleted gear.
- `sync`: which refusals are final.

## Impact

- API and app. The contract of the API and the database stay the same.
- `ipnet`, which was already an indirect dependency, becomes a direct one.
