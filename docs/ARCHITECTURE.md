# Architecture (Latch)

Single-module Android app: Kotlin, Compose, Material You.

```text
UI (LatchApp) → RuleStore / SettingsStore
                     ↓
              RuleEngine.fire / evaluate
                     ↓
         Receivers + LatchMonitorService + TimeScheduler
```

- Rules stay on-device. `INTERNET` is used only by the HTTP GET action.
- **Triggers** come from system broadcasts (battery, connectivity, boot, …) and optional app-watch / time alarms.
- **Clock rules** use one exact alarm each; they do not need the monitor.
- **Monitor** runs only when `RuleLogic.needsMonitor` says so; a non-waking watchdog alarm and a persisted job restart it.
- **Actions** run in `RuleEngine` (notify, ringer, brightness, open app/URL, shell via optional root/Shizuku).
- **Product flavors** only change install id (`applicationIdSuffix`); source `namespace` stays `com.endroid.latch`.

### Cooldowns & latching

Pure helpers live in `RuleLogic` (battery thresholds, SSID match, time windows, cooldown).  
`RuleEngine` owns SharedPreferences for last-fire timestamps and side effects.
