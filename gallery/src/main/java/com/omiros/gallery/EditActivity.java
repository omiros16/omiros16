package com.omiros.gallery;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Crop and rotate one photo. The result is saved as a new photo next to the original, with the
 * original's date so it sits beside it in the timeline; the original is never touched.
 */
public class EditActivity extends Activity implements CropView.Listener {
    static final String EXTRA_DATE = "date";
    static final String EXTRA_PATH = "path";
    static final String EXTRA_NAME = "name";
    static final String EXTRA_ID = "id";

    private static final int SAVE_MAX = 4096;  // longest side of the saved crop
    private static final String[] RATIO_NAMES = {"Ελεύθερο", "Τετράγωνο", "4:3", "3:4", "16:9", "9:16"};
    private static final float[] RATIOS = {0, 1, 4f / 3, 3f / 4, 16f / 9, 9f / 16};

    private Uri uri;
    private String mime;
    private CropView crop;
    private ProgressBar progress;
    private TextView save;
    private TextView reset;
    private final TextView[] chips = new TextView[RATIOS.length];
    private int ratio;
    private boolean saving;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Theme.init(this);
        Theme.edgeToEdge(this, true);
        uri = getIntent().getData();
        mime = getIntent().getType();
        if (uri == null) {
            finish();
            return;
        }
        setContentView(buildUi());
        loadPreview();
    }

    private int dp(float v) {
        return Theme.dp(this, v);
    }

    private void loadPreview() {
        progress.setVisibility(View.VISIBLE);
        final ContentResolver cr = getContentResolver();
        final int max = Math.min(2048, Math.max(getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels));
        MainActivity.BG.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap b = null;
                try {
                    b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri), new ImageDecoder.OnHeaderDecodedListener() {
                        @Override
                        public void onHeaderDecoded(ImageDecoder d, ImageDecoder.ImageInfo info, ImageDecoder.Source s) {
                            int w = info.getSize().getWidth();
                            int h = info.getSize().getHeight();
                            float k = max / (float) Math.max(w, h);
                            if (k < 1) d.setTargetSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
                        }
                    });
                } catch (IOException | RuntimeException | OutOfMemoryError ignored) {
                    // said below
                }
                final Bitmap result = b;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isDestroyed()) return;
                        progress.setVisibility(View.GONE);
                        if (result == null) {
                            Toast.makeText(EditActivity.this, "Δεν ανοίγει αυτή η φωτογραφία για επεξεργασία", Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        crop.setBitmap(result);
                        onCropChanged();
                    }
                });
            }
        });
    }

    @Override
    public void onCropChanged() {
        boolean changed = crop.isChanged();
        save.setEnabled(changed && !saving);
        save.setAlpha(changed && !saving ? 1 : 0.4f);
        reset.setVisibility(changed ? View.VISIBLE : View.INVISIBLE);
    }

    private void setRatio(int i) {
        ratio = i;
        for (int k = 0; k < chips.length; k++) {
            boolean on = k == i;
            chips[k].setTextColor(on ? 0xFF0A305F : 0xFFFFFFFF);
            chips[k].setBackground(Theme.ripple(on ? Theme.PLAYER : 0x26FFFFFF, dp(18), on ? 0xFF0A305F : 0xFFFFFFFF));
            chips[k].setSelected(on);
        }
    }

    // ---- saving ----

    private void save() {
        if (saving || !crop.isChanged()) return;
        saving = true;
        onCropChanged();
        progress.setVisibility(View.VISIBLE);
        final float[] region = CropMath.toSource(crop.crop(), crop.rotation());
        final int rotation = crop.rotation();
        final Intent in = getIntent();
        final ContentResolver cr = getContentResolver();
        MainActivity.BG.execute(new Runnable() {
            @Override
            public void run() {
                Uri out = null;
                String error = null;
                try {
                    out = write(cr, region, rotation, in.getLongExtra(EXTRA_DATE, 0), in.getStringExtra(EXTRA_PATH),
                            in.getStringExtra(EXTRA_NAME));
                } catch (IOException | RuntimeException | OutOfMemoryError e) {
                    error = e.getMessage();
                }
                final Uri result = out;
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isDestroyed()) return;
                        saving = false;
                        progress.setVisibility(View.GONE);
                        if (result == null) {
                            Toast.makeText(EditActivity.this, "Δεν αποθηκεύτηκε" + (err != null ? ": " + err : ""), Toast.LENGTH_LONG).show();
                            onCropChanged();
                            return;
                        }
                        Toast.makeText(EditActivity.this, "Αποθηκεύτηκε ως νέα φωτογραφία", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK, new Intent().setData(result).putExtra(EXTRA_ID, ContentUris.parseId(result)));
                        finish();
                    }
                });
            }
        });
    }

    /** Decode only the cropped region (sharp, up to SAVE_MAX), turn it, and add it to MediaStore. */
    private Uri write(ContentResolver cr, final float[] r, int rotation, long date, String path, String name) throws IOException {
        Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri), new ImageDecoder.OnHeaderDecodedListener() {
            @Override
            public void onHeaderDecoded(ImageDecoder d, ImageDecoder.ImageInfo info, ImageDecoder.Source s) {
                int w = info.getSize().getWidth();
                int h = info.getSize().getHeight();
                float k = Math.min(1, SAVE_MAX / Math.max((r[2] - r[0]) * w, (r[3] - r[1]) * h));
                int sw = Math.max(1, Math.round(w * k));
                int sh = Math.max(1, Math.round(h * k));
                if (k < 1) d.setTargetSize(sw, sh);
                Rect rc = new Rect(Math.round(r[0] * sw), Math.round(r[1] * sh), Math.round(r[2] * sw), Math.round(r[3] * sh));
                rc.intersect(0, 0, sw, sh);
                d.setCrop(rc);
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            }
        });
        if (rotation != 0) {
            Matrix m = new Matrix();
            m.postRotate(rotation);
            Bitmap turned = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (turned != b) b.recycle();
            b = turned;
        }
        boolean png = "image/png".equals(mime) || "image/webp".equals(mime); // keep transparency
        ContentValues v = new ContentValues();
        String base = name == null ? "IMG" : name.replaceFirst("\\.[^.]*$", "");
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, base + "-edit" + (png ? ".png" : ".jpg"));
        v.put(MediaStore.MediaColumns.MIME_TYPE, png ? "image/png" : "image/jpeg");
        // photos may only go under DCIM/ or Pictures/; anything else (Download/, apps' folders) goes to Pictures/Gallery/
        boolean allowed = path != null && (path.startsWith("DCIM/") || path.startsWith("Pictures/"));
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, allowed ? path : "Pictures/Gallery/");
        if (date > 0) v.put(MediaStore.MediaColumns.DATE_TAKEN, date);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri out = cr.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (out == null) throw new IOException("MediaStore");
        try {
            try (OutputStream os = cr.openOutputStream(out)) {
                if (os == null || !b.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, os)) {
                    throw new IOException("compress");
                }
            }
            v.clear();
            v.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(out, v, null, null);
            return out;
        } catch (IOException | RuntimeException e) {
            cr.delete(out, null, null);
            throw e;
        } finally {
            b.recycle();
        }
    }

    // ---- layout ----

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        crop = new CropView(this, this);
        root.addView(crop);
        progress = new ProgressBar(this);
        progress.setIndeterminateTintList(ColorStateList.valueOf(Theme.PLAYER));
        root.addView(progress, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER));

        final LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView cancel = Theme.iconButton(this, R.drawable.ic_close, "Ακύρωση", 0xFFFFFFFF);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(48), dp(48));
        clp.setMargins(dp(4), dp(8), dp(4), dp(8));
        top.addView(cancel, clp);
        TextView title = new TextView(this);
        title.setText("Περικοπή");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(20);
        title.setAccessibilityHeading(true);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        save = new TextView(this);
        save.setText("Αποθήκευση");
        save.setTextColor(0xFF0A305F);
        save.setTextSize(15);
        save.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        save.setGravity(Gravity.CENTER);
        save.setPadding(dp(20), 0, dp(20), 0);
        save.setBackground(Theme.ripple(Theme.PLAYER, dp(20), 0xFF0A305F));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        slp.rightMargin = dp(16);
        top.addView(save, slp);
        root.addView(top, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        final LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(16), 0, dp(16), 0);
        for (int i = 0; i < RATIOS.length; i++) {
            final int k = i;
            TextView chip = new TextView(this);
            chip.setText(RATIO_NAMES[i]);
            chip.setTextSize(14);
            chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(16), 0, dp(16), 0);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setRatio(k);
                    crop.setRatio(RATIOS[k]);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            if (i > 0) lp.leftMargin = dp(8);
            row.addView(chip, lp);
            chips[i] = chip;
        }
        scroll.addView(row);
        bottom.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        ImageView rotate = Theme.iconButton(this, R.drawable.ic_rotate, "Περιστροφή αριστερά", 0xFFFFFFFF);
        rotate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                crop.turnLeft();
            }
        });
        tools.addView(rotate, new LinearLayout.LayoutParams(dp(48), dp(48)));
        reset = new TextView(this);
        reset.setText("Επαναφορά");
        reset.setTextColor(0xFFFFFFFF);
        reset.setTextSize(14);
        reset.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        reset.setGravity(Gravity.CENTER);
        reset.setPadding(dp(16), 0, dp(16), 0);
        reset.setBackground(Theme.ripple(0, dp(20), 0xFFFFFFFF));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setRatio(0);
                crop.reset();
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        rlp.leftMargin = dp(24);
        tools.addView(reset, rlp);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(12);
        bottom.addView(tools, tlp);
        root.addView(bottom, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        setRatio(0);

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top.setPadding(i.left, i.top, i.right, 0);
                bottom.setPadding(i.left, 0, i.right, i.bottom + dp(16));
                // the picture fits between the bars
                crop.setPadding(i.left, i.top + dp(64), i.right, i.bottom + dp(16 + 36 + 12 + 48));
                return WindowInsets.CONSUMED;
            }
        });
        return root;
    }
}
