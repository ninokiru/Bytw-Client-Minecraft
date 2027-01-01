// Minecraft protocol VarInt helpers.

/// Reads a VarInt from a byte slice. Returns (value, new_pos) or None on truncation/overflow.
pub fn read_varint(buf: &[u8], pos: usize) -> Option<(u32, usize)> {
    let mut result: u32 = 0;
    let mut p = pos;
    for i in 0..5 {
        let b = *buf.get(p)?;
        p += 1;
        result |= ((b & 0x7F) as u32) << (i * 7);
        if b & 0x80 == 0 {
            return Some((result, p));
        }
    }
    None
}

/// Reads a VarInt incrementally from an async stream.
/// Returns Ok(None) on clean EOF before any byte was read.
pub async fn read_varint_async<R>(r: &mut R) -> anyhow::Result<Option<u32>>
where
    R: tokio::io::AsyncReadExt + Unpin,
{
    let mut result: u32 = 0;
    for i in 0..5 {
        let mut byte = [0u8; 1];
        let n = r.read(&mut byte).await?;
        if n == 0 {
            if i == 0 {
                return Ok(None); // clean close between frames
            }
            anyhow::bail!("stream closed mid-varint");
        }
        result |= ((byte[0] & 0x7F) as u32) << (i * 7);
        if byte[0] & 0x80 == 0 {
            return Ok(Some(result));
        }
    }
    anyhow::bail!("varint too long (5 bytes, unterminated)")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn round_trip_small() {
        let buf = [0x05];
        assert_eq!(read_varint(&buf, 0), Some((5, 1)));
    }

    #[test]
    fn round_trip_multi() {
        // 2097152 = 0x200000 encodes as 80 80 80 01
        let buf = [0x80, 0x80, 0x80, 0x01];
        assert_eq!(read_varint(&buf, 0), Some((2097152, 4)));
    }

    #[test]
    fn rejects_unterminated() {
        let buf = [0x80, 0x80, 0x80, 0x80, 0x80];
        assert_eq!(read_varint(&buf, 0), None);
    }
}
