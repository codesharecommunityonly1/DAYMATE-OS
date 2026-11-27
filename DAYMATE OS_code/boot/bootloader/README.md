# Bootloader integration contract

No bootloader files or flashing commands are stored here. Unlocking,
fastboot operations and verified-boot changes require explicit approval and a
real target device.

Future work must preserve Android verified boot where supported and record
exact commands, device state and integrity evidence. Emulator success is not
evidence for physical bootloader compatibility.
