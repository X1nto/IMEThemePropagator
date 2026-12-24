package dev.xinto.imetheme;

import android.os.ParcelFileDescriptor;

interface IFontProvider {
    ParcelFileDescriptor openFont(String hash);
}
