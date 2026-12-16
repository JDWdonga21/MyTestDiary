package com.kuderitest.mytestdiary.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImageUtil {

    public static String copyImageToInternal(Context context, Uri uri) {
        try {
            File dir = new File(context.getFilesDir(), "images");
            if (!dir.exists()) dir.mkdirs();

            String fileName = "img_" + System.currentTimeMillis() + ".jpg";
            File dest = new File(dir, fileName);

            InputStream is = context.getContentResolver().openInputStream(uri);
            FileOutputStream os = new FileOutputStream(dest);
            byte[] buf = new byte[4096];
            int len;
            while ((len = is.read(buf)) > 0) os.write(buf, 0, len);
            is.close();
            os.close();

            return dest.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void deleteImage(String filePath) {
        if (filePath != null) {
            File f = new File(filePath);
            if (f.exists()) f.delete();
        }
    }
}
