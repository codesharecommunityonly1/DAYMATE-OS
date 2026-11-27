# DAYMATE applications

Platform-neutral application models live here:

- `assistant/`: bounded conversation state;
- `notes/`: local note validation and storage model;
- `tasks/`: task states and transitions;
- `files/`: declarative file scope and query model, no filesystem I/O;
- `browser/`: offline-first URL decision policy, no network requests.

These are not Android applications. Real APK targets belong under
`packages/apps/Daymate*` inside an authorized AOSP checkout.
