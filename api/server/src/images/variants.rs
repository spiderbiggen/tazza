//! Makes the sizes that are kept from an uploaded file.

use super::{ProcessError, Size};
use image::imageops::FilterType;
use image::metadata::Orientation;
use image::{DynamicImage, ImageDecoder, ImageFormat, ImageReader, Limits};
use std::io::Cursor;

/// The most memory that a decoded photo may take, about 44 megapixels. A small file can hold a
/// picture that is much larger.
const MAX_DECODED_BYTES: u64 = 128 * 1024 * 1024;

/// How much detail to keep, up to 100.
const QUALITY: f32 = 80.0;

/// The files to keep of a photo, both WebP.
#[derive(Debug)]
pub struct Variants {
    pub thumb: Vec<u8>,
    pub full: Vec<u8>,
    /// The size of `full`.
    pub width: u32,
    pub height: u32,
}

/// Makes the sizes to keep. Nothing of the metadata of the `file` ends up in them.
pub fn make(file: &[u8]) -> Result<Variants, ProcessError> {
    let full = shrink(decode(file)?, Size::Full);
    let thumb = shrink(full.clone(), Size::Thumb);
    Ok(Variants {
        thumb: encode(&thumb)?,
        full: encode(&full)?,
        width: full.width(),
        height: full.height(),
    })
}

/// Reads the photo and turns it upright.
fn decode(file: &[u8]) -> Result<DynamicImage, ProcessError> {
    let format = image::guess_format(file).map_err(|_| ProcessError::Unsupported)?;
    if !matches!(
        format,
        ImageFormat::Jpeg | ImageFormat::Png | ImageFormat::WebP
    ) {
        return Err(ProcessError::Unsupported);
    }
    let mut limits = Limits::default();
    limits.max_alloc = Some(MAX_DECODED_BYTES);
    let mut reader = ImageReader::with_format(Cursor::new(file), format);
    reader.limits(limits);
    let mut decoder = reader.into_decoder().map_err(broken)?;
    if decoder.total_bytes() > MAX_DECODED_BYTES {
        return Err(ProcessError::TooManyPixels);
    }
    // Damaged metadata is no reason to refuse a photo.
    let orientation = decoder.orientation().unwrap_or(Orientation::NoTransforms);
    let mut photo = DynamicImage::from_decoder(decoder).map_err(broken)?;
    photo.apply_orientation(orientation);
    Ok(photo)
}

#[expect(
    clippy::needless_pass_by_value,
    reason = "map_err passes the error by value"
)]
fn broken(error: image::ImageError) -> ProcessError {
    match error {
        image::ImageError::Limits(_) => ProcessError::TooManyPixels,
        _ => ProcessError::Broken,
    }
}

/// Makes the photo fit the size. A smaller one stays as it is.
fn shrink(photo: DynamicImage, size: Size) -> DynamicImage {
    let max = size.max_side();
    if photo.width() <= max && photo.height() <= max {
        photo
    } else {
        photo.resize(max, max, FilterType::CatmullRom)
    }
}

fn encode(photo: &DynamicImage) -> Result<Vec<u8>, ProcessError> {
    let (width, height) = (photo.width(), photo.height());
    let encoded = if photo.color().has_alpha() {
        let pixels = photo.to_rgba8();
        webp::Encoder::from_rgba(&pixels, width, height).encode_simple(false, QUALITY)
    } else {
        let pixels = photo.to_rgb8();
        webp::Encoder::from_rgb(&pixels, width, height).encode_simple(false, QUALITY)
    };
    encoded
        .map(|file| file.to_vec())
        .map_err(|_| ProcessError::Encode)
}

#[cfg(test)]
pub mod tests {
    use super::*;
    use image::{Rgb, RgbImage, Rgba, RgbaImage};

    const RED: Rgb<u8> = Rgb([200, 30, 30]);
    const BLUE: Rgb<u8> = Rgb([30, 30, 200]);

    pub fn file(photo: &DynamicImage, format: ImageFormat) -> Vec<u8> {
        let mut file = Cursor::new(Vec::new());
        photo.write_to(&mut file, format).unwrap();
        file.into_inner()
    }

    /// A photo whose left half is red and whose right half is blue.
    pub fn photo(width: u32, height: u32) -> DynamicImage {
        RgbImage::from_fn(width, height, |x, _| if x < width / 2 { RED } else { BLUE }).into()
    }

    fn open(file: &[u8]) -> DynamicImage {
        assert_eq!(image::guess_format(file).unwrap(), ImageFormat::WebP);
        image::load_from_memory(file).unwrap()
    }

    fn is_red(photo: &DynamicImage, x: u32, y: u32) -> bool {
        let pixel = photo.to_rgb8()[(x, y)];
        pixel[0] > pixel[2]
    }

    /// Adds EXIF data to a JPEG: an orientation, and a text that must not be kept.
    fn with_exif(jpeg: &[u8], orientation: u8) -> Vec<u8> {
        let mut exif = b"Exif\0\0II*\0\x08\0\0\0\x01\0".to_vec();
        exif.extend([
            0x12,
            0x01,
            3,
            0,
            1,
            0,
            0,
            0,
            orientation,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
        ]);
        exif.extend(b"SECRET-LOCATION");
        let length = u16::try_from(exif.len() + 2).unwrap().to_be_bytes();
        [&jpeg[..2], &[0xFF, 0xE1], &length, &exif, &jpeg[2..]].concat()
    }

    #[test]
    fn each_accepted_format_gives_two_webp_sizes() {
        for format in [ImageFormat::Jpeg, ImageFormat::Png, ImageFormat::WebP] {
            let variants = make(&file(&photo(2048, 1024), format)).unwrap();

            assert_eq!((variants.width, variants.height), (1024, 512));
            let full = open(&variants.full);
            assert_eq!((full.width(), full.height()), (1024, 512));
            assert!(is_red(&full, 10, 10) && !is_red(&full, 1000, 500));
            let thumb = open(&variants.thumb);
            assert_eq!((thumb.width(), thumb.height()), (256, 128));
        }
    }

    #[test]
    fn a_small_photo_is_not_enlarged() {
        let variants = make(&file(&photo(300, 20), ImageFormat::Png)).unwrap();

        assert_eq!((variants.width, variants.height), (300, 20));
        assert_eq!(open(&variants.thumb).width(), 256);
    }

    #[test]
    fn a_sideways_photo_is_turned_and_its_metadata_dropped() {
        // 6: the camera was held so that the photo has to be turned a quarter clockwise.
        let jpeg = with_exif(&file(&photo(400, 200), ImageFormat::Jpeg), 6);

        let variants = make(&jpeg).unwrap();

        assert_eq!((variants.width, variants.height), (200, 400));
        let full = open(&variants.full);
        assert!(is_red(&full, 100, 20) && !is_red(&full, 100, 380));
        for kept in [&variants.full, &variants.thumb] {
            for word in [&b"SECRET"[..], b"EXIF", b"Exif"] {
                assert!(!kept.windows(word.len()).any(|part| part == word));
            }
        }
    }

    #[test]
    fn transparency_is_kept() {
        let cut_out = RgbaImage::from_pixel(50, 50, Rgba([200, 30, 30, 0]));

        let variants = make(&file(&cut_out.into(), ImageFormat::Png)).unwrap();

        assert_eq!(open(&variants.full).to_rgba8()[(25, 25)][3], 0);
    }

    #[test]
    fn other_files_are_not_supported() {
        let gif = b"GIF89a\x01\0\x01\0\0\0\0;";
        let files: [&[u8]; 4] = [
            b"<svg xmlns='http://www.w3.org/2000/svg'/>",
            gif,
            b"text",
            b"",
        ];
        for file in files {
            assert!(matches!(make(file), Err(ProcessError::Unsupported)));
        }
    }

    #[test]
    fn a_file_that_ends_early_is_broken() {
        for format in [ImageFormat::Png, ImageFormat::WebP] {
            let whole = file(&photo(64, 64), format);
            let error = make(&whole[..whole.len() / 2]).unwrap_err();
            assert!(matches!(error, ProcessError::Broken), "{format:?}: {error}");
        }
    }

    #[test]
    fn a_small_file_with_a_huge_picture_is_refused() {
        // The size is in the header, so nothing else has to be right.
        let mut png = file(&photo(8, 8), ImageFormat::Png);
        png[16..24].copy_from_slice(&[0, 0, 0xC3, 0x50, 0, 0, 0xC3, 0x50]);
        let checksum = crc32(&png[12..29]).to_be_bytes();
        png[29..33].copy_from_slice(&checksum);

        assert!(matches!(make(&png), Err(ProcessError::TooManyPixels)));
    }

    fn crc32(bytes: &[u8]) -> u32 {
        !bytes.iter().fold(u32::MAX, |crc, byte| {
            (0..8).fold(crc ^ u32::from(*byte), |crc, _| {
                (crc >> 1) ^ (0xEDB8_8320 * (crc & 1))
            })
        })
    }
}
