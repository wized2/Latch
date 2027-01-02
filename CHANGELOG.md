## Unreleased

### Fixed
- Time-window and weekday rules no longer get missed while the phone sleeps
- Alarms are set again after an app update or a time zone change
- Restarting the monitor no longer re-fires headphone or dock rules
- Back returns to the rule list instead of closing the app

### Changed
- The background monitor runs only when a rule needs it, and its watchdog no longer wakes the phone
- The whole interface is translated into Spanish, German and Brazilian Portuguese
- Redesigned rule cards, editor and settings

## 0.11.0

### New
- **Brazilian Portuguese** for notifications, the widget and the accessibility service (thanks @guirbmuller)
- **Spanish** translation of those strings is now complete
- **Import** accepts recipe files (`{"rules": [...]}`) as well as exported rule lists; imported rules still arrive switched off
- New recipes: Bedtime wind-down, Car Bluetooth and Commute music

## 0.10.0

### New
- **Rule stats**: every rule card shows how many times it fired and when ("Fired 12× · 5 min ago"); battery rules now record their runs too
- **Tag filters and sorting** on the home list, plus a "Recent first" sort; search also matches tags, notes and actions, and every word must match
- **Undo delete**: deleting a rule shows an Undo bar instead of a confirmation dialog
- **Timed pause**: pause for 1 hour, 8 hours or until resumed from the top-bar menu; a banner shows when automation resumes
- **Rule-to-rule actions**: Enable rule, Disable rule and Run rule (by name), plus Switch profile, Pause/Resume automation and Screen timeout
- **More conditions**: airplane mode, Bluetooth, device locked/unlocked, headphones connected
- **More variables**: `%day`, `%rule`, `%charging`, `%wifi` (alongside `%battery %ssid %time %date %profile`); Speak now expands variables too
- Warning on cards whose actions need Shizuku or root when neither is available
- Four more starter templates (Night mode, Weekday morning, Bluetooth music, Storage alert)

### Faster and lighter
- Rules are parsed once and served from memory instead of re-reading the file on every trigger event
- Variables are resolved only when a text uses them, and expanded in a single pass

### Fixes
- A Wi-Fi name (or other value) that itself contains a variable such as `%time` is no longer expanded a second time
- Card summaries show both conditions with their AND/OR logic
- The empty-state template list scrolls on small screens

## 0.9.0

### Security
- `%ssid`, `%profile` and the other variables are now shell-quoted in Shell actions, so a hostile Wi-Fi name like `a;reboot;` can no longer run commands
- Imported rules arrive switched off, and a bad entry in the file skips only that rule
- The Plugin API "run rule" and the exact-alarm path now respect Pause, profile, conditions and cooldown
- Backups are off (`allowBackup=false`) so rules, shell commands and URLs never leave the device through cloud backup

### Fixes
- Saving, toggling or editing a rule no longer re-fires other rules (a Wi-Fi rule could recurse until the app crashed)
- One unreadable rule can no longer wipe every rule; rules are written atomically and a copy of an unreadable file is kept
- Edits from the screen, widget and engine can no longer overwrite each other (one lock for the rules file)
- A timed-out Shizuku command is no longer run again up to 4 times; Shell actions now log their exit code and output
- Daily-time rules fire once, not twice
- Wi-Fi connect no longer fires twice; "App removed/installed" no longer fires on every app update
- "App opened" no longer re-fires for dialogs, the keyboard or other windows inside the same app
- Speak (TTS) actually speaks and releases the engine
- Same rule can't run twice at once, and a short minimum gap stops rules that trigger themselves
- Settings no longer freezes while it checks root access
- Number fields can be cleared and retyped; the profile picker lists your own profiles
- The rule list says "paused" when automation is paused

### New
- **Bluetooth device filter**: Bluetooth connected/disconnected rules can target one device by name or address instead of every device
- HTTP GET actions expand `%battery`, `%ssid`, `%time`, `%date` and `%profile` (URL-encoded)
- Share button on exported rules and other text dialogs

### Editor
- Day-of-week rules use day chips and a time field instead of a raw bitmask number
- Changing a rule's trigger resets its fields, so a battery value can no longer turn into a day mask that fires at midnight
- Time-window rules validate the end time before they can be saved

### Fixes
- The **Media mounted** trigger now actually fires (its broadcast was never registered)
- Rule cards show readable schedules: "Weekdays at 07:30" instead of "Day mask 62", and time windows show their end time

## 0.8.0

### Security
- Package names are validated before `am force-stop`, so a rule can no longer inject shell commands
- The Plugin API switch in Settings is now honored by the receiver
- HTTP GET action accepts only http(s), logs host only, always closes the connection

### Reliability
- Shell and `su` calls have real timeouts (a hung process no longer blocks the rule thread)
- `su` availability is cached for 30 s

### Build
- CI: Gradle cache, timeout, concurrency, APK signature check; PRs build stable only
- Unit tests for package-name and URL validation

## 0.7.0

- Accessibility for APP_OPENED; UsageStats fallback; stronger sticky monitor notes
