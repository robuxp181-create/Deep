# DupeHunter

Client-side Fabric 1.21.11 dupe scanner and desync prober.

## What it does

- Fingerprints the server: command tree, `/plugins`, `/version`
- Queries DupeDB for known exploits matching the server
- Runs desync probes against containers and block interactions
- Snapshots inventory before/after; flags only net-positive item gain
- Auto-loops a flagged probe (does not invent new exploits)
- Maps the ForceOP permission surface (does not self-grant OP)

## Keybinds

| Key | Action |
|-----|--------|
| G | Full scan (fingerprint + DupeDB) |
| H | Run desync probes (open container first) |
| J | ForceOP surface probe |
| K | Toggle auto-loop |
| L | Dump probe results |
| O | Stop everything |

## Config

Generated at `config/dupehunter.json`:

```json
{
  "burstCount": 3,
  "clickGapTicks": 1,
  "waitAfterProbeTicks": 10,
  "confirmSlot": 0,
  "autoLoop": false,
  "maxAutoCycles": 5,
  "autoCycleDelayTicks": 20
}
