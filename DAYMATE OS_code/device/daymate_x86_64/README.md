# `daymate_x86_64` product boundary

No AOSP `AndroidProducts.mk`, product makefile or device makefile is stored in
this repository. Creating those files outside a real checkout would produce
unbuildable and misleading configuration.

The future product must be derived from the frozen Cuttlefish x86_64 baseline at
`android-16.0.0_r4`, then validated on a dedicated Linux/KVM host. Required
review points:

- keep SELinux enforcing and do not use `test-keys`;
- include only approved DAYMATE packages and overlays;
- preserve the API 36 / SPL `2025-12-05` baseline;
- record all added packages, permissions and overlays in the source inventory;
- do not infer physical-PC boot support from Cuttlefish success.
