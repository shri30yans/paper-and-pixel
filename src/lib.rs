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
}
