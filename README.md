# The Sovereign (Forge 1.20.1)

Two-phase end-game boss with cutscenes and 3D powers.

## Build the jar (no local setup needed)
1. Create a GitHub repository and push this whole folder (`git init && git add . && git commit -m init && git push`).
2. Open the **Actions** tab -> **Build mod jar** -> open the latest run -> download the artifact `sovereign-jar`.
3. Put `sovereign-0.1.0.jar` in your `mods` folder (Forge 47.x, Minecraft 1.20.1).
4. Get the boss with the **Sovereign Spawn Egg** (creative tab: Spawn Eggs).

If the build fails, open the failed step in Actions and send the red error lines.

## What is in this stage
- Phase 1: every normal hit only shows an INFINITY error (health/status/teleport stay fixed). `/kill` still kills it -> cutscene -> Phase 2.
- Phase 2: real health bar (config), any erase attempt (`/kill`, discard, setHealth(0), ...) is refused and answered with THE WORLD IS END.
- Real death in Phase 2 -> OH NO / THE END IS COMING / eye in space / TO BE CONTINUE -> END.
- Powers in Phase 2: Heavenly Dragon and Singularity (black hole). Both are 3D models, no vanilla particles.

Config: `config/sovereign-common.toml` (players killed by THE WORLD IS END, Phase 2 health, max damage per hit).
