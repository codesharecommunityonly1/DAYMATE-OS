# Init integration boundary

No `init.rc`, `init*.rc`, property override or service definition is stored here
because there is no AOSP source tree to own it.

Future rules must be added inside the checkout and reviewed for:

- least privilege and correct SELinux domain;
- no permissive domains and no `test-keys`;
- explicit ownership of any DAYMATE service lifecycle;
- no silent network access or model installation;
- boot-time state compatible with the visible microphone indicator.
