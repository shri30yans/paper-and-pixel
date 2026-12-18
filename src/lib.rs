use jni::{
    objects::{JClass, JObjectArray, JString},
    sys::jstring,
    JNIEnv,
};
use std::{fs, io::Write};

// Android renders each page, including international text, to JPEG. PDF objects
// embed those images directly, so the shared document needs no fonts or network.
fn pdf(pages: &[Vec<u8>]) -> Vec<u8> {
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
        object(&mut out, &mut offsets, id, format!("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im0 {} 0 R >> >> /Contents {} 0 R >>", id+1, id+2).as_bytes());
        let mut body = format!("<< /Type /XObject /Subtype /Image /Width 1190 /Height 1684 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length {} >>\nstream\n", image.len()).into_bytes();
        body.extend_from_slice(image);
        body.extend_from_slice(b"\nendstream");
        object(&mut out, &mut offsets, id + 1, &body);
        let stream = b"q 595 0 0 842 0 0 cm /Im0 Do Q\n";
        let mut body = format!("<< /Length {} >>\nstream\n", stream.len()).into_bytes();
        body.extend_from_slice(stream);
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
) -> jstring {
    let result = (|| -> Result<(), String> {
        let path: String = env.get_string(&path).map_err(|e| e.to_string())?.into();
        let count = env.get_array_length(&pages).map_err(|e| e.to_string())?;
        if count == 0 {
            return Err("Add a photo first".into());
        }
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
        fs::write(path, pdf(&images)).map_err(|e| e.to_string())
    })();
    match result {
        Ok(()) => std::ptr::null_mut(),
        Err(e) => env
            .new_string(e)
            .map_or(std::ptr::null_mut(), |s| s.into_raw()),
    }
}
