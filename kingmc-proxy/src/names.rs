// Packet id -> name table, loaded from packet_names.json next to the binary.
// Only ids verified against wiki.vg live here; everything else logs as a raw id.

use anyhow::{Context, Result};
use serde::Deserialize;
use std::collections::HashMap;
use std::path::Path;

#[derive(Deserialize, Clone)]
pub struct PacketNames {
    pub protocol: u32,
    pub version: String,
    pub names: HashMap<String, HashMap<String, String>>,
    #[serde(default)]
    pub watch_play_s2c: Vec<String>,
}

impl PacketNames {
    pub fn load(path: &Path) -> Result<Self> {
        let raw = std::fs::read_to_string(path)
            .with_context(|| format!("reading {}", path.display()))?;
        let table: PacketNames =
            serde_json::from_str(&raw).with_context(|| format!("parsing {}", path.display()))?;
        Ok(table)
    }

    /// Key format: "{state}_{dir}" e.g. "play_s2c", "login_c2s".
    pub fn name_for(&self, key: &str, id: u32) -> Option<&str> {
        self.names
            .get(key)
            .and_then(|m| m.get(&format!("{:#04x}", id)))
            .map(|s| s.as_str())
    }

    /// Watch list as u32 ids.
    pub fn watch_ids(&self) -> Vec<u32> {
        self.watch_play_s2c
            .iter()
            .filter_map(|hex| u32::from_str_radix(hex.trim_start_matches("0x"), 16).ok())
            .collect()
    }
}
