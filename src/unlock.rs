#[derive(Debug, PartialEq)]
pub enum UnlockStatus {
    Unlocked,
    AlreadyOpen,
}

pub fn unlock_pdf(input: &[u8], password: &str) -> Result<(UnlockStatus, Vec<u8>), String> {
    if input.len() < 5 || !input.starts_with(b"%PDF") {
        return Err("Could not read that PDF: not a PDF file".into());
    }
    let mut doc = lopdf::Document::load_mem(input).map_err(|e| format!("Could not read that PDF: {e}"))?;
    if !doc.is_encrypted() {
        return Ok((UnlockStatus::AlreadyOpen, input.to_vec()));
    }
    doc.decrypt(password).map_err(|e| {
        let text = e.to_string().to_lowercase();
        if text.contains("unsupported") || text.contains("not implemented") {
            format!("Could not unlock that PDF: {e}")
        } else {
            "Wrong password".to_string()
        }
    })?;
    if doc.is_encrypted() {
        doc.trailer.remove(b"Encrypt");
    }
    let mut out = Vec::new();
    doc.save_to(&mut out)
        .map_err(|e| format!("Could not write the unlocked PDF: {e}"))?;
    Ok((UnlockStatus::Unlocked, out))
}
