# Maximum content width, and scrolling Settings

Status: ready-for-agent
Blocked by: —
Spec: ../spec.md

## What

- Add one shared 600 dp maximum content width to `McDimens`.
- **Mod filter, mod versions, licenses:** limit and centre each row. The list itself fills the window, so its side margins scroll it. Headers stay full width.
- **License dialog:** the same maximum width.
- **Settings:** limit and centre the content. Make it scroll when it's taller than the window, with the footer at the bottom when it fits. `WelcomeScreen` already solves the same minimum-height problem.

## Acceptance

- On a phone in portrait these screens look as they do today.
- On a tablet the content is centred and at most 600 dp wide, and dragging beside a list scrolls it.
- On a landscape phone every Settings row and footer link can be reached.
