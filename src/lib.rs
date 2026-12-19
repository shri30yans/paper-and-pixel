mod pdf;
mod unlock;

use jni::{
    objects::{JBooleanArray, JClass, JObjectArray, JString},
    sys::jstring,
    JNIEnv,
};
use std::fs;
use unlock::UnlockStatus;

fn jni_error(env: &JNIEnv, message: String) -> jstring {
    env.new_string(message)
        .map_or(std::ptr::null_mut(), |s| s.into_raw())
}

fn jni_ok(env: &JNIEnv, message: &str) -> jstring {
    env.new_string(message)
        .map_or(std::ptr::null_mut(), |s| s.into_raw())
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
        fs::write(path, pdf::assemble(&images, &landscape)).map_err(|e| e.to_string())
    })();
    match result {
        Ok(()) => std::ptr::null_mut(),
        Err(e) => jni_error(&env, e),
    }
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
        let bytes = fs::read(&input).map_err(|e| format!("Could not read that PDF: {e}"))?;
        let (status, unlocked) = unlock::unlock_pdf(&bytes, &password)?;
        fs::write(&output, unlocked).map_err(|e| e.to_string())?;
        Ok(if status == UnlockStatus::AlreadyOpen {
            "already".into()
        } else {
            "unlocked".into()
        })
    })();
    match result {
        Ok(status) => jni_ok(&env, &status),
        Err(e) => jni_error(&env, format!("error:{e}")),
    }
}

#[cfg(test)]
mod tests {
    use super::pdf::assemble;
    use super::unlock::{unlock_pdf, UnlockStatus};

    #[test]
    fn pdf_embeds_jpeg_pages_and_orientations() {
        let portrait = vec![0xff, 0xd8, 0xff, 0xd9];
        let landscape = vec![0xff, 0xd8, 0x00, 0xd9];
        let out = assemble(&[portrait.clone(), landscape.clone()], &[0, 1]);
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
        let out = assemble(&[], &[]);
        let text = String::from_utf8_lossy(&out);
        assert!(text.contains("/Count 0"));
        assert!(text.contains("trailer"));
    }

    fn encrypted_sample(password: &str) -> Vec<u8> {
        let plain = assemble(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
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
        let (status, unlocked) = unlock_pdf(&locked, "secret").unwrap();
        assert_eq!(status, UnlockStatus::Unlocked);
        let doc = lopdf::Document::load_mem(&unlocked).unwrap();
        assert!(!doc.is_encrypted());
        assert!(unlocked.starts_with(b"%PDF"));
    }

    #[test]
    fn rejects_a_wrong_password() {
        let locked = encrypted_sample("secret");
        let err = unlock_pdf(&locked, "nope").unwrap_err();
        assert_eq!(err, "Wrong password");
    }

    #[test]
    fn reports_an_already_unlocked_pdf() {
        let plain = assemble(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
        let (status, same) = unlock_pdf(&plain, "").unwrap();
        assert_eq!(status, UnlockStatus::AlreadyOpen);
        assert_eq!(same, plain);
    }

    #[test]
    fn rejects_corrupt_pdf_bytes() {
        let err = unlock_pdf(b"not a pdf", "secret").unwrap_err();
        assert!(err.contains("Could not read that PDF"));
    }

    #[test]
    fn unlocks_aes_256_pdfs() {
        use lopdf::encryption::crypt_filters::{Aes256CryptFilter, CryptFilter};
        use std::collections::BTreeMap;
        use std::sync::Arc;
        let plain = assemble(&[vec![0xff, 0xd8, 0xff, 0xd9]], &[0]);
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
        let (status, unlocked) = unlock_pdf(&locked, "secret").unwrap();
        assert_eq!(status, UnlockStatus::Unlocked);
        assert!(!lopdf::Document::load_mem(&unlocked).unwrap().is_encrypted());
    }
}
