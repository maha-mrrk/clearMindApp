package com.ClearMind.app;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

@CapacitorPlugin(name = "DownloadPDF")
public class PDFDownloaderPlugin extends Plugin {

    private static final String TAG = "ClearMindPDF";

    @PluginMethod
    public void saveToDownloads(PluginCall call) {
        String fileName = call.getString("fileName");
        String base64Data = call.getString("base64Data");

        if (fileName == null || base64Data == null) {
            Log.e(TAG, "Missing parameters");
            call.reject("Missing fileName or base64Data");
            return;
        }

        Context context = getContext();
        boolean success = false;
        String savedPath = "";

        try {
            // Décoder le base64
            byte[] pdfBytes = Base64.decode(base64Data, Base64.DEFAULT);
            Log.d(TAG, "PDF size: " + pdfBytes.length + " bytes");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // ========== ANDROID 10+ (API 29+) ==========
                // Utiliser MediaStore pour écrire dans le dossier Téléchargements public

                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                values.put(MediaStore.Downloads.IS_PENDING, 1);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ClearMind");

                Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                Uri itemUri = context.getContentResolver().insert(collection, values);

                if (itemUri != null) {
                    try (OutputStream os = context.getContentResolver().openOutputStream(itemUri)) {
                        if (os != null) {
                            os.write(pdfBytes);
                            os.flush();
                        }
                    }

                    // Marquer comme disponible
                    values.clear();
                    values.put(MediaStore.Downloads.IS_PENDING, 0);
                    context.getContentResolver().update(itemUri, values, null, null);

                    success = true;
                    savedPath = itemUri.toString();
                    Log.d(TAG, "PDF saved via MediaStore: " + savedPath);
                } else {
                    throw new Exception("Failed to create MediaStore entry");
                }

            } else {
                // ========== ANDROID 9 ET MOINS ==========
                // Écrire directement dans /sdcard/Download/ClearMind/

                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File clearMindDir = new File(downloadsDir, "ClearMind");

                if (!clearMindDir.exists()) {
                    boolean created = clearMindDir.mkdirs();
                    Log.d(TAG, "Created directory: " + created);
                }

                File file = new File(clearMindDir, fileName);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(pdfBytes);
                    fos.flush();
                }

                success = true;
                savedPath = file.getAbsolutePath();
                Log.d(TAG, "PDF saved to: " + savedPath);
            }

            // Retourner le résultat au JavaScript
            JSObject ret = new JSObject();
            ret.put("success", success);
            ret.put("path", savedPath);
            ret.put("fileName", fileName);
            call.resolve(ret);

        } catch (Exception e) {
            Log.e(TAG, "Error saving PDF", e);
            call.reject("Error saving PDF: " + e.getMessage());
        }
    }
}