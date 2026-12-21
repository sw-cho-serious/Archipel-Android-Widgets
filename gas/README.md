# Optional private folder sync

Archipel works without this service. Never publish your deployed URL, credentials or private folder ID. Anyone with a paired device can download supported files from the selected folder. Use a dedicated folder with public-safe creations only.

1. Create a separate Apps Script project. Copy Code.gs and appsscript.json from here. Enable the manifest in project settings.
2. In Script Properties set `ARCHIPEL_FOLDER_ID` to your own folder ID. Do not put the ID in source control. Run `checkSetup` privately and review the Drive read-only permission. The OAuth scope is wider than the folder restriction enforced in code.
3. Deploy as a web app running as the owner. The endpoint must accept unauthenticated HTTP requests for the pairing protocol. Apps Script quotas apply. If you cannot allow that, use local file import.
4. Run `createPairingCode`, then read `SPACE_PAIR_CODE` in Script Properties. In Archipel’s Inbox pair using the deployment URL ending in /exec and that temporary code.
5. Review each creation. To revoke access use the device management functions in Code.gs. Disconnecting in the app alone does not revoke a server token.

See [protocol](../GAS-API.md). Run `node gas/tests/mock.cjs` from the repository root to check the mock service offline. No remote service is configured by the archive.
