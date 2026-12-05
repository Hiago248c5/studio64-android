# Studio 64 in a Codespace

Studio 64 is starting on **port 8064**. Open it from the **Ports** tab (the globe icon next to
8064), or from the notification that pops up. The address looks like
`https://<your-codespace>-8064.app.github.dev`.

- **First time:** the page asks for your Super Mario 64 (USA) ROM and builds the game
  (20-30 minutes). This only happens once per Codespace.
- **AI assistant:** set it up in Studio 64's AI settings (your own API key or login), like on a PC.
- **Play on your phone:** in Studio 64, use **Share → Playable game**, download the zip and import
  it in the Studio 64 Player app.
- **Keep port 8064 private** (the default). The game built from your ROM contains Nintendo's code
  and assets: never make the port public.
- **Stop the Codespace** when you're done (github.com/codespaces → ⋯ → Stop), so it doesn't use up
  your free hours. Your projects stay in it until you delete it.

If the page doesn't open, Studio 64's log is in `/tmp/studio64.log`
(run `bash .devcontainer/start.sh` in the terminal to start it again).
