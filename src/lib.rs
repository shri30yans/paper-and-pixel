use jni::{
    objects::{JBooleanArray, JClass, JObjectArray, JString},
    sys::jstring,
    JNIEnv,
};
use std::{fs, io::Write};

// Android renders each page, including international text, to JPEG. PDF objects
// embed those images directly, so the shared document needs no fonts or network.
fn pdf(pages: &[Vec<u8>], landscape: &[u8]) -> Vec<u8> {
    let count = 2 + pages.len() * 3;
    let mut out = b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n".to_vec();
    let mut offsets = vec![0usize; count + 1];
    fn object(out: &mut Vec<u8>, offsets: &mut [usize], id: usize, body: &[u8]) {
        offsets[id] = out.len();
        write!(out, "{id} 0 obj\n").unwrap();
        out.extend_from_slice(body);
        out.extend_from_slice(b"\nendobj\n");
    }
    object(
        &mut out,
        &mut offsets,
        1,
        b"<< /Type /Catalog /Pages 2 0 R >>",
    );
    let kids = (0..pages.len())
        .map(|i| format!("{} 0 R", 3 + i * 3))
        .collect::<Vec<_>>()
        .join(" ");
    object(
        &mut out,
        &mut offsets,
        2,
        format!("<< /Type /Pages /Count {} /Kids [{}] >>", pages.len(), kids).as_bytes(),
    );
    for (i, image) in pages.iter().enumerate() {
        let id = 3 + i * 3;
        let (page_width, page_height, image_width, image_height) = if landscape[i] != 0 {
            (842, 595, 1684, 1190)
        } else {
            (595, 842, 1190, 1684)
        };
        object(&mut out, &mut offsets, id, format!("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {page_width} {page_height}] /Resources << /XObject << /Im0 {} 0 R >> >> /Contents {} 0 R >>", id+1, id+2).as_bytes());
        let mut body = format!("<< /Type /XObject /Subtype /Image /Width {image_width} /Height {image_height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length {} >>\nstream\n", image.len()).into_bytes();
        body.extend_from_slice(image);
        body.extend_from_slice(b"\nendstream");
        object(&mut out, &mut offsets, id + 1, &body);
        let stream = format!("q {page_width} 0 0 {page_height} 0 0 cm /Im0 Do Q\n");
        let mut body = format!("<< /Length {} >>\nstream\n", stream.len()).into_bytes();
        body.extend_from_slice(stream.as_bytes());
        body.extend_from_slice(b"endstream");
        object(&mut out, &mut offsets, id + 2, &body);
    }
    let xref = out.len();
    write!(out, "xref\n0 {}\n0000000000 65535 f \n", count + 1).unwrap();
    for offset in &offsets[1..] {
        write!(out, "{offset:010} 00000 n \n").unwrap();
    }
    write!(
        out,
        "trailer\n<< /Size {} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n",
        count + 1
    )
    .unwrap();
    out
}

#[no_mangle]
pub extern "system" fn Java_com_photonotes_MainActivity_writePdf(
    mut env: JNIEnv,
    _: JClass,
    path: JString,
    pages: JObjectArray,
    orientations: JBooleanArray,
) -> jstring {
    let result = (|| -> Result<(), String> {
        let path: String = env.get_string(&path).map_err(|e| e.to_string())?.into();
        let count = env.get_array_length(&pages).map_err(|e| e.to_string())?;
        if count == 0 {
            return Err("Add a photo first".into());
        }
        if env
            .get_array_length(&orientations)
            .map_err(|e| e.to_string())?
            != count
        {
            return Err("Page orientations do not match the page count".into());
        }
        let mut landscape = vec![0; count as usize];
        env.get_boolean_array_region(&orientations, 0, &mut landscape)
            .map_err(|e| e.to_string())?;
        let mut images = Vec::new();
        for i in 0..count {
            let obj = env
                .get_object_array_element(&pages, i)
                .map_err(|e| e.to_string())?;
            images.push(
                env.convert_byte_array(jni::objects::JByteArray::from(obj))
                    .map_err(|e| e.to_string())?,
            );
        }
        fs::write(path, pdf(&images, &landscape)).map_err(|e| e.to_string())
    })();
    match result {
        Ok(()) => std::ptr::null_mut(),
        Err(e) => env
            .new_string(e)
            .map_or(std::ptr::null_mut(), |s| s.into_raw()),
    }
}

#[derive(Debug, PartialEq)]
enum UnlockStatus {
    Unlocked,
    AlreadyOpen,
}

fn unlock_pdf(input: &[u8], password: &str) -> Result<(UnlockStatus, Vec<u8>), String> {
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

#[no_mangle]
pub extern "system" fn Java_com_photonotes_MainActivity_unlockPdf(
    mut env: JNIEnv,
    _: JClass,
    input: JString,
    output: JString,
    password: JString,
) -> jstring {
    let result = (|| -> Result<String, String> {
        let input: String = env.get_string(&input).map_err(|e| e.to_string())?.into();
        let output: String = env.get_string(&output).map_err(|e| e.to_string())?.into();
        let password: String = env.get_string(&password).map_err(|e| e.to_string())?.into();
        let bytes = fs::read(&input).map_err(|e| e.to_string())?;
        let (status, unlocked) = unlock_pdf(&bytes, &password)?;
        if status == UnlockStatus::AlreadyOpen {
            fs::write(&output, &unlocked).map_err(|e| e.to_string())?;
            return Ok("already".into());
        }
        fs::write(&output, unlocked).map_err(|e| e.to_string())?;
        Ok("unlocked".into())
    })();
    match result {
        Ok(status) => env
            .new_string(status)
            .map_or(std::ptr::null_mut(), |s| s.into_raw()),
        Err(e) => env
            .new_string(format!("error:{e}"))
            .map_or(std::ptr::null_mut(), |s| s.into_raw()),
    }
}

#[cfg(test)]
mod tests {
    use super::pdf;

    #[test]
    fn pdf_embeds_jpeg_pages_and_orientations() {
        let portrait = vec![0xff, 0xd8, 0xff, 0xd9];
        let landscape = vec![0xff, 0xd8, 0x00, 0xd9];
        let out = pdf(&[portrait.clone(), landscape.clone()], &[0, 1]);
        let text = String::from_utf8_lossy(&out);
        assert!(out.starts_with(b"%PDF-1.4"));
        assert!(text.contains("/Count 2"));
        assert!(text.contains("/MediaBox [0 0 595 842]"));
        assert!(text.contains("/MediaBox [0 0 842 595]"));
        assert!(text.contains("/Filter /DCTDecode"));
        assert!(out.windows(portrait.len()).any(|w| w == portrait.as_slice()));
        assert!(out.windows(landscape.len()).any(|w| w == landscape.as_slice()));
        assert!(text.contains("%%EOF"));
    }

    #[test]
    fn empty_document_still_writes_a_valid_trailer() {
        let out = pdf(&[], &[]);
        let text = String::from_utf8_lossy(&out);
        assert!(text.contains("/Count 0"));
        assert!(text.contains("trailer"));
    }

    fn encrypted_sample(password: &str) -> Vec<u8> {
        let plain = pdf(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
        let mut doc = lopdf::Document::load_mem(&plain).unwrap();
        doc.trailer.set(
            b"ID",
            lopdf::Object::Array(vec![
                lopdf::Object::string_literal("pdf-maker-test-id"),
                lopdf::Object::string_literal("pdf-maker-test-id"),
            ]),
        );
        let state = lopdf::EncryptionState::try_from(lopdf::EncryptionVersion::V2 {
            document: &doc,
            owner_password: password,
            user_password: password,
            key_length: 128,
            permissions: lopdf::Permissions::all(),
        })
        .unwrap();
        doc.encrypt(&state).unwrap();
        let mut out = Vec::new();
        doc.save_to(&mut out).unwrap();
        out
    }

    #[test]
    fn unlocks_a_password_protected_pdf() {
        let locked = encrypted_sample("secret");
        let (status, unlocked) = super::unlock_pdf(&locked, "secret").unwrap();
        assert_eq!(status, super::UnlockStatus::Unlocked);
        let doc = lopdf::Document::load_mem(&unlocked).unwrap();
        assert!(!doc.is_encrypted());
        assert!(unlocked.starts_with(b"%PDF"));
    }

    #[test]
    fn rejects_a_wrong_password() {
        let locked = encrypted_sample("secret");
        let err = super::unlock_pdf(&locked, "nope").unwrap_err();
        assert_eq!(err, "Wrong password");
    }

    #[test]
    fn reports_an_already_unlocked_pdf() {
        let plain = pdf(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
        let (status, same) = super::unlock_pdf(&plain, "").unwrap();
        assert_eq!(status, super::UnlockStatus::AlreadyOpen);
        assert_eq!(same, plain);
    }

    #[test]
    fn unlocks_aes_256_pdfs() {
        use lopdf::encryption::crypt_filters::{Aes256CryptFilter, CryptFilter};
        use std::collections::BTreeMap;
        use std::sync::Arc;
        let plain = pdf(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
        let mut doc = lopdf::Document::load_mem(&plain).unwrap();
        let key = [0x11u8; 32];
        let filter: Arc<dyn CryptFilter> = Arc::new(Aes256CryptFilter);
        let state = lopdf::EncryptionState::try_from(lopdf::EncryptionVersion::V5 {
            encrypt_metadata: true,
            crypt_filters: BTreeMap::from([(b"StdCF".to_vec(), filter)]),
            file_encryption_key: &key,
            stream_filter: b"StdCF".to_vec(),
            string_filter: b"StdCF".to_vec(),
            owner_password: "secret",
            user_password: "secret",
            permissions: lopdf::Permissions::all(),
        })
        .unwrap();
        doc.encrypt(&state).unwrap();
        let mut locked = Vec::new();
        doc.save_to(&mut locked).unwrap();
        let (status, unlocked) = super::unlock_pdf(&locked, "secret").unwrap();
        assert_eq!(status, super::UnlockStatus::Unlocked);
        assert!(!lopdf::Document::load_mem(&unlocked).unwrap().is_encrypted());
    }
}
