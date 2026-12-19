use std::io::Write;

// Android renders each page, including international text, to JPEG. PDF objects
// embed those images directly, so the shared document needs no fonts or network.
pub fn assemble(pages: &[Vec<u8>], landscape: &[u8]) -> Vec<u8> {
    let count = 2 + pages.len() * 3;
    let mut out = b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n".to_vec();
    let mut offsets = vec![0usize; count + 1];
    fn object(out: &mut Vec<u8>, offsets: &mut [usize], id: usize, body: &[u8]) {
        offsets[id] = out.len();
        let _ = writeln!(out, "{id} 0 obj");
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
        let (page_width, page_height, image_width, image_height) = if landscape.get(i).copied().unwrap_or(0) != 0 {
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
    let _ = writeln!(out, "xref");
    let _ = writeln!(out, "0 {}", count + 1);
    let _ = writeln!(out, "0000000000 65535 f ");
    for offset in &offsets[1..] {
        let _ = writeln!(out, "{offset:010} 00000 n ");
    }
    let _ = write!(
        out,
        "trailer\n<< /Size {} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n",
        count + 1
    );
    out
}
