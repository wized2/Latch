# Latch 0.12.0

### Fixed
- Time-window and weekday rules no longer get missed while the phone sleeps
- Alarms are set again after an app update or a time zone change
- Restarting the monitor no longer re-fires headphone or dock rules
- Back returns to the rule list instead of closing the app

### Changed
- The background monitor runs only when a rule needs it, and its watchdog no longer wakes the phone
- The whole interface is translated into Spanish, German and Brazilian Portuguese
- Redesigned rule cards, editor and settings

Full details are in [CHANGELOG.md](https://github.com/wized2/Latch/blob/main/CHANGELOG.md).
