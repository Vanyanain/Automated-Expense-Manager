package com.smartwallet.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.annotation.Nullable;
import androidx.camera.core.ImageProxy;

import java.nio.ByteBuffer;

/**
 * Helpers for turning CameraX frames into Bitmaps. ImageCapture with the
 * default JPEG output gives us a single plane we can decode directly.
 */
public final class ImageUtil {

    private ImageUtil() {}

    /**
     * Decode an {@link ImageProxy} (JPEG format from ImageCapture) into a Bitmap.
     * Returns null if the buffer can't be decoded.
     */
    @Nullable
    public static Bitmap toBitmap(ImageProxy image) {
        if (image.getPlanes().length == 0) return null;
        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
        buffer.rewind();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
    }
}
