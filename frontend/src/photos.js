// Photos straight from a phone are often 4000 pixels wide and several megabytes. Before uploading, each one
// is redrawn at most 1600 pixels on its longest side and saved as a JPEG: usually 150-400 KB and still sharp.
const MAX_SIDE = 1600;
const JPEG_QUALITY = 0.85;

export const MAX_PHOTOS = 10;

export function photoUrl(photoId) {
    return `/api/photos/${photoId}`;
}

// The small version (at most 640 pixels, about 30-60 KB) for car lists and strips of little pictures. The
// server answers with the photo itself when it is small already.
export function thumbUrl(photoId) {
    return `/api/photos/${photoId}/thumbnail`;
}

// A company logo is drawn at most 400 pixels on its longest side, which is still sharp at the 76 pixels the
// seller's page shows it at. It is saved as WebP, which keeps see-through backgrounds see-through; a browser
// that can't write WebP gives a PNG instead. An SVG logo is drawn at the full 400 pixels.
const LOGO_SIDE = 400;
const LOGO_QUALITY = 0.9;

// Throws if the browser can't open the file as an image
export async function shrinkLogo(file) {
    const image = await openImage(file);
    const width = image.width || LOGO_SIDE;
    const height = image.height || LOGO_SIDE;
    const isVector = file.type === 'image/svg+xml';
    const scale = isVector ? LOGO_SIDE / Math.max(width, height) : Math.min(1, LOGO_SIDE / Math.max(width, height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    canvas.getContext('2d').drawImage(image.source, 0, 0, canvas.width, canvas.height);
    image.close();

    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/webp', LOGO_QUALITY));
    if (!blob) {
        throw new Error('The logo could not be saved');
    }
    return blob;
}

// createImageBitmap opens photos the right way up but not SVG files, which an <img> can open
async function openImage(file) {
    try {
        const bitmap = await createImageBitmap(file);
        return {source: bitmap, width: bitmap.width, height: bitmap.height, close: () => bitmap.close()};
    } catch (bitmapError) {
        const url = URL.createObjectURL(file);
        try {
            const img = new Image();
            img.src = url;
            await img.decode();
            return {source: img, width: img.naturalWidth, height: img.naturalHeight, close: () => URL.revokeObjectURL(url)};
        } catch {
            URL.revokeObjectURL(url);
            throw bitmapError;
        }
    }
}

// Throws if the browser can't open the file as an image (for example an iPhone HEIC photo on Windows)
export async function shrinkPhoto(file) {
    // Modern browsers turn the bitmap the right way up, following the rotation the camera recorded
    const bitmap = await createImageBitmap(file);
    const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.round(bitmap.width * scale);
    canvas.height = Math.round(bitmap.height * scale);

    const context = canvas.getContext('2d');
    // JPEG has no transparency; give see-through PNGs a white background instead of black
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    bitmap.close();

    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', JPEG_QUALITY));
    if (!blob) {
        throw new Error('The photo could not be saved');
    }
    return blob;
}
