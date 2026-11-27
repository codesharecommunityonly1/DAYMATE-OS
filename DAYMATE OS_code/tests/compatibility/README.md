# Compatibility tests

CDD/CTS compatibility cannot be verified without an Android 16 build and device. The frozen baseline is `android-16.0.0_r4`, API 36; current online docs may reference newer branches and must not change that baseline.

Local compatibility checks are limited to frozen build/device/product descriptors in `BuildConfiguration`, `DeviceProfile` and `ProductManifest`, executed by `tools/verify_system.py`.

Run CTS/VTS only after an authorized AOSP build boots.
