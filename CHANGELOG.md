# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Humanizer system for anti-cheat bypass across multiple modules
- Auto-tool integration for Nuker, AutoTool, PacketMine
- Cube rotation rewrite for Nuker (vector math instead of Direction enum)

### Changed
- Improved anti-cheat bypass across all combat and movement modules
- Enhanced packet flight with humanizer

### Fixed
- Cube rotation bug in Nuker when rotating camera
- AutoTool duplicate setting conflict

---

## [1.0.0] - 2024-01-15

### Added
- Initial release of Meteor Client fork
- Anti-cheat bypass improvements for all major modules
- Humanizer system for anti-cheat bypass
- Auto-tool integration for mining modules

### Changed
- Modernized build system with Gradle KTS
- Updated to Minecraft 1.21.4 (26.4.1)
- Improved build pipeline with GitHub Actions

### Fixed
- Multiple compilation errors for Minecraft 1.21.4 compatibility
- Various module bugs and crashes

---

## Version History

| Version | Minecraft | Date | Notes |
|---------|-----------|------|-------|
| 1.0.0 | 1.21.4 (26.4.1) | 2024-01-15 | Initial release with anti-cheat bypass improvements |