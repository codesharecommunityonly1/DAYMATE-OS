# Kernel boundary

No kernel source is stored here. The frozen kernel family is `android16-6.12`
for x86_64. Only `configuration/` contains locally testable validation rules.

A future kernel build must happen on Linux from the authorized kernel manifest,
with GKI and module compatibility preserved. Do not fork the kernel blindly and
do not disable security options to work around integration issues.
