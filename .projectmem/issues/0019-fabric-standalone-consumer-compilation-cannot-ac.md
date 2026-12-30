# #0019 Fabric standalone consumer compilation cannot access PacketContextProvider through player.getUUID() when only the permissions module is installed.

- 2026-12-30T09:09:19Z `issue`: Fabric standalone consumer compilation cannot access PacketContextProvider through player.getUUID() when only the permissions module is installed.
- 2026-12-30T09:09:48Z `attempt`: Use the UUID already passed to GameProfile for the selector parsing check, without another networking dependency. (worked)
- 2026-12-30T09:09:51Z `fix`: The isolated verification/fabric build now succeeds with the existing permission module.
