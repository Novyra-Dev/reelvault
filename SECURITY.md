# Security Policy

## Supported versions

Only the latest version of Reelvault receives fixes.

## Reporting a vulnerability

Please do not open a public issue for a security problem.

- Use GitHub's [private vulnerability reporting](https://github.com/Novyra-Dev/reelvault/security/advisories/new) (the **Security** tab of this repository), if it is enabled
- If it is not available, open an issue that says you have a security concern, **without** technical details, and a maintainer will arrange a private channel

Please include what you found, how to reproduce it and the affected version. You can expect an acknowledgement as soon as a maintainer is able to look at it.

## Scope

Reelvault stores everything locally and has no server and no network access, so the most relevant issues are:

- Data being readable by other apps or leaving the device
- Problems in the backup import that could crash the app or corrupt data
- Unsafe handling of files (posters, backups)
