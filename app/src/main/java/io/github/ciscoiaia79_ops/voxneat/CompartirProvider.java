package io.github.ciscoiaia79_ops.voxneat;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Sirve el WAV limpio para compartir (WhatsApp, etc.) con tipo MIME
 * audio/x-wav y nombre terminado en .wav, para que la app que lo recibe
 * lo reconozca como audio y no como archivo BIN generico.
 * Solo expone archivos de cache/compartir, con permiso de lectura
 * concedido por el intent (grantUriPermissions).
 */
public class CompartirProvider extends ContentProvider {

    public static final String AUTHORITY = "io.github.ciscoiaia79_ops.voxneat.compartir";
    public static final String MIME_WAV = "audio/x-wav";

    @Override
    public boolean onCreate() {
        return true;
    }

    private File archivoDe(Uri uri) {
        String nombre = uri.getLastPathSegment();
        if (nombre == null) return null;
        // Sin rutas: solo el nombre del archivo dentro de cache/compartir.
        nombre = new File(nombre).getName();
        if (!nombre.toLowerCase().endsWith(".wav")) return null;
        return new File(new File(getContext().getCacheDir(), "compartir"), nombre);
    }

    @Override
    public String getType(Uri uri) {
        return MIME_WAV;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        File f = archivoDe(uri);
        if (f == null || !f.isFile()) throw new FileNotFoundException(String.valueOf(uri));
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        File f = archivoDe(uri);
        MatrixCursor c = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null && f.isFile()) {
            c.addRow(new Object[]{f.getName(), f.length()});
        }
        return c;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        throw new UnsupportedOperationException();
    }
}
