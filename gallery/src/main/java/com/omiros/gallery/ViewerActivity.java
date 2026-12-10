package com.omiros.gallery;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.os.Build;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Full-screen photo / video viewer. Also opens what other apps send: "Open with", and the camera's
 * thumbnail, which opens on the new shot with every other photo and video one swipe away.
 */
public class ViewerActivity extends Activity implements Pager.Host, ZoomView.Listener, DismissLayout.Host {
    static final String EXTRA_ID = "id";
    /** The exact list the grid was showing, so swiping follows it; null after a process restart. */
    static List<Media> handoff;

    private static final int REQ_FAV = 1;
    private static final int REQ_TRASH = 2;
    private static final int REQ_RESTORE = 3;
    private static final int REQ_DELETE = 4;
    private static final int REQ_EDIT = 5;
    // what camera apps send when their thumbnail is tapped (the secure one comes from the lock screen)
    static final String REVIEW = "android.provider.action.REVIEW";
    static final String REVIEW_SECURE = "android.provider.action.REVIEW_SECURE";
    static final String CAMERA_REVIEW = "com.android.camera.action.REVIEW";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE, HH:mm", Sections.GREEK);

    private final ExecutorService decoder = Executors.newSingleThreadExecutor();
    private final HashMap<Long, Bitmap> full = new HashMap<>(); // sharp bitmaps for the current page and its neighbours
    private final HashSet<Long> decoding = new HashSet<>();
    private List<Media> items = new ArrayList<>();
    private int mode;
    private long bucket;
    private boolean external; // opened by another app
    private boolean single;   // ...and only its one file can be shown
    private long autoplay = Long.MIN_VALUE;
    private long pendingId;
    private int maxSide;
    private boolean chrome = true;
    private boolean closing;

    private Pager pager;
    private FrameLayout stage;
    private Glass top;
    private Glass bottom;
    private TextView title;
    private TextView subtitle;
    private ImageView all;
    private ImageView share;
    private ImageView edit;
    private ImageView fav;
    private ImageView info;
    private ImageView trash;
    private ImageView restore;
    private ImageView delete;
    private VideoPlayer videoBox;
    private View videoClose;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Theme.init(this);
        Theme.edgeToEdge(this, true); // always on black
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        getWindow().setAttributes(lp);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        // shortcut: one decode at up to 1.5x the screen, no tiles; deep zoom on huge photos is soft. Upgrade with BitmapRegionDecoder.
        maxSide = Math.min(4096, Math.max(dm.widthPixels, dm.heightPixels) * 3 / 2);

        Intent in = getIntent();
        String action = in.getAction();
        Uri data = in.getData();
        external = data != null && (Intent.ACTION_VIEW.equals(action) || REVIEW.equals(action)
                || REVIEW_SECURE.equals(action) || CAMERA_REVIEW.equals(action));
        boolean secure = REVIEW_SECURE.equals(action);
        if (secure) setShowWhenLocked(true); // over the lock screen: only the photo just taken, nothing else
        mode = external ? Media.ALL : in.getIntExtra(MainActivity.EXTRA_MODE, Media.ALL);
        bucket = in.getLongExtra(MainActivity.EXTRA_BUCKET, 0);
        setContentView(buildUi());

        if (external) {
            String mime = in.getType() != null ? in.getType() : getContentResolver().getType(data);
            Media m = Media.external(data, mime);
            long id = secure ? -1 : Media.idOf(this, data);
            if (m.video && saved == null) autoplay = id >= 0 ? id : -1;
            if (saved != null && saved.containsKey(EXTRA_ID)) id = saved.getLong(EXTRA_ID);
            // show the file right away; when it is in MediaStore, swap in the whole library around it
            showSingle(m);
            if (id >= 0) loadList(id, m);
            return;
        }
        final long id = saved != null ? saved.getLong(EXTRA_ID) : in.getLongExtra(EXTRA_ID, -1);
        if (handoff != null) {
            items = handoff;
            handoff = null;
            start(id);
            return;
        }
        loadList(id, null);
    }

    private void showSingle(Media m) {
        single = true;
        items = new ArrayList<>();
        items.add(m);
        pager.show(0);
        updateChrome();
        if (m.video && autoplay == -1) {
            autoplay = Long.MIN_VALUE;
            play(m);
        }
    }

    /** Loads what this screen shows (everything, an album, the trash) and opens it on {@code id}. */
    private void loadList(final long id, final Media fallback) {
        final ContentResolver cr = getContentResolver();
        MainActivity.BG.execute(new Runnable() {
            @Override
            public void run() {
                List<Media> list;
                try {
                    list = Media.filter(Media.load(cr, mode == Media.TRASH), mode, bucket);
                } catch (RuntimeException e) {
                    list = new ArrayList<>(); // e.g. the permission was revoked
                }
                final List<Media> result = list;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isDestroyed()) return;
                        boolean found = false;
                        for (Media m : result) found |= m.id == id;
                        if (!found && fallback != null) {
                            // without the photos permission only the file itself is readable
                            if (autoplay != Long.MIN_VALUE) autoplay = -1;
                            showSingle(fallback);
                            return;
                        }
                        single = false;
                        items = new ArrayList<>(result);
                        start(id);
                    }
                });
            }
        });
    }

    private void start(long id) {
        if (items.isEmpty()) {
            finish();
            return;
        }
        int index = 0;
        for (int i = 0; i < items.size(); i++) if (items.get(i).id == id) index = i;
        pager.show(index);
        onPageChanged(index);
        if (autoplay == id && items.get(index).video) play(items.get(index));
        autoplay = Long.MIN_VALUE;
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        Media m = current();
        if (m != null) out.putLong(EXTRA_ID, m.id);
    }

    @Override
    protected void onPause() {
        super.onPause();
        videoBox.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        decoder.shutdownNow();
        videoBox.stop();
    }

    @Override
    public void onBackPressed() { // Android 11-12; newer versions use interceptBack()
        if (videoBox.getVisibility() == View.VISIBLE && !single) closeVideo();
        else super.onBackPressed();
    }

    private Object backCallback;

    /** While a video is open, back closes it; otherwise the system's predictive back animation runs. */
    private void interceptBack(boolean on) {
        if (Build.VERSION.SDK_INT < 33) return;
        OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
        if (on && backCallback == null) {
            OnBackInvokedCallback cb = new OnBackInvokedCallback() {
                @Override
                public void onBackInvoked() {
                    closeVideo();
                }
            };
            d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallback = cb;
        } else if (!on && backCallback != null) {
            d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback);
            backCallback = null;
        }
    }

    private Media current() {
        int p = pager.position();
        return p >= 0 && p < items.size() ? items.get(p) : null;
    }

    // ---- pages ----

    @Override
    public int count() {
        return items.size();
    }

    @Override
    public void bind(ZoomView v, int position) {
        Media m = items.get(position);
        if (v.id != m.id) v.reset(m.id, m.video);
        v.setContentDescription(m.video ? "Βίντεο, πάτα για αναπαραγωγή" : "Φωτογραφία");
        Bitmap b = full.get(m.id);
        if (b != null) {
            v.setBitmap(b);
            return;
        }
        if (!v.hasBitmap()) {
            Bitmap t = Thumbs.get(this).cached(m.id);
            if (t != null) v.setBitmap(t);
        }
        decode(m);
    }

    @Override
    public void onPageChanged(int position) {
        HashSet<Long> keep = new HashSet<>();
        for (int p = position - 1; p <= position + 1; p++) if (p >= 0 && p < items.size()) keep.add(items.get(p).id);
        full.keySet().retainAll(keep);
        updateChrome();
    }

    private void decode(final Media m) {
        if (!m.inMediaStore() && m.video) return; // nothing to show behind the player
        if (!decoding.add(m.id)) return;
        final ContentResolver cr = getContentResolver();
        decoder.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap b = null;
                try {
                    if (m.video) {
                        b = cr.loadThumbnail(m.uri, new Size(maxSide, maxSide), null);
                    } else {
                        b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, m.uri), new ImageDecoder.OnHeaderDecodedListener() {
                            @Override
                            public void onHeaderDecoded(ImageDecoder d, ImageDecoder.ImageInfo info, ImageDecoder.Source src) {
                                int w = info.getSize().getWidth();
                                int h = info.getSize().getHeight();
                                float k = maxSide / (float) Math.max(w, h);
                                if (k < 1) d.setTargetSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
                                d.setAllocator(ImageDecoder.ALLOCATOR_HARDWARE); // keeps big bitmaps off the Java heap
                            }
                        });
                    }
                } catch (Exception | OutOfMemoryError ignored) {
                    // unreadable or unsupported: the page says so
                }
                final Bitmap result = b;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        decoding.remove(m.id);
                        if (isDestroyed()) return;
                        int p = pager.position();
                        for (int i = p - 1; i <= p + 1; i++) {
                            if (i >= 0 && i < items.size() && items.get(i).id == m.id && result != null) full.put(m.id, result);
                        }
                        for (int i = 0; i < pager.getChildCount(); i++) {
                            ZoomView v = (ZoomView) pager.getChildAt(i);
                            if (v.id != m.id) continue;
                            if (result != null) v.setBitmap(result);
                            else v.setBroken();
                        }
                    }
                });
            }
        });
    }

    @Override
    public void onTap(ZoomView v) {
        Media m = current();
        if (m != null && m.video) play(m);
        else setChrome(!chrome);
    }

    // ---- swipe down to close ----

    @Override
    public boolean canDismiss() {
        ZoomView page = pager.current();
        boolean videoOpen = videoBox.getVisibility() == View.VISIBLE;
        return !closing && !items.isEmpty() && page != null && !(videoOpen ? videoBox.isZoomed() : page.isZoomed());
    }

    @Override
    public View[] moving() {
        return new View[]{stage, videoBox};
    }

    @Override
    public void onDismissDrag(boolean started) {
        // the bars step aside while the picture is pulled down, and come back if it is let go
        Theme.fadeIn(top, !started && chrome);
        Theme.fadeIn(bottom, !started && chrome);
    }

    /** Back to whatever opened the viewer: the grid, or the camera. */
    @Override
    public void dismiss() {
        if (closing) return;
        closing = true;
        final DismissLayout root = (DismissLayout) stage.getParent();
        android.animation.ValueAnimator out = android.animation.ValueAnimator.ofFloat(root.offset(), root.getHeight());
        out.setDuration(160);
        out.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator a) {
                root.apply((Float) a.getAnimatedValue());
            }
        });
        out.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                finish();
                overridePendingTransition(0, 0); // it has already slid away
            }
        });
        videoBox.pause();
        out.start();
    }

    // ---- top and bottom bars ----

    private void setChrome(boolean show) {
        chrome = show;
        Theme.fadeIn(top, show);
        Theme.fadeIn(bottom, show);
        systemBars(show);
    }

    private void systemBars(boolean show) {
        WindowInsetsController c = getWindow().getInsetsController();
        if (c == null) return;
        c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if (show) c.show(WindowInsets.Type.systemBars());
        else c.hide(WindowInsets.Type.systemBars());
    }

    private void updateChrome() {
        Media m = current();
        if (m == null) return;
        if (m.date > 0) {
            title.setText(Actions.date(m.date));
            subtitle.setText(m.expires > 0 ? "Σβήνεται οριστικά σε " + Actions.daysLeft(m.expires) + " ημέρες"
                    : WHEN.format(Instant.ofEpochMilli(m.date).atZone(ZoneId.systemDefault())));
        } else {
            title.setText(m.name);
            subtitle.setText(null);
        }
        boolean store = m.inMediaStore();
        boolean inTrash = mode == Media.TRASH;
        show(all, external && !single);
        show(edit, !m.video && !inTrash);
        show(fav, store && !inTrash);
        show(info, store);
        show(trash, store && !inTrash);
        show(restore, store && inTrash);
        show(delete, store && inTrash);
        if (fav != null) {
            fav.setImageResource(m.favorite ? R.drawable.ic_heart_filled : R.drawable.ic_heart);
            fav.setImageTintList(ColorStateList.valueOf(m.favorite ? 0xFFFFB3C1 : 0xFFFFFFFF));
            String d = m.favorite ? "Αφαίρεση από τα αγαπημένα" : "Προσθήκη στα αγαπημένα";
            fav.setContentDescription(d);
            fav.setTooltipText(d);
        }
    }

    private static void show(View v, boolean on) {
        v.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    // ---- actions ----

    private void edit() {
        Media m = current();
        startActivityForResult(new Intent(this, EditActivity.class)
                .setDataAndType(m.uri, m.mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .putExtra(EditActivity.EXTRA_DATE, m.date)
                .putExtra(EditActivity.EXTRA_PATH, m.path)
                .putExtra(EditActivity.EXTRA_NAME, m.name), REQ_EDIT);
    }

    private List<Media> one() {
        Media m = current();
        pendingId = m.id;
        return Collections.singletonList(m);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != RESULT_OK) return;
        if (requestCode == REQ_EDIT && data != null) {
            // the edited copy sits next to the original; open it, or just it when the library is out of reach
            long id = data.getLongExtra(EditActivity.EXTRA_ID, -1);
            Media copy = Media.external(data.getData(), "image/jpeg");
            if (id >= 0) loadList(id, single ? copy : null);
            else showSingle(copy);
            return;
        }
        if (requestCode == REQ_FAV) {
            for (Media m : items) if (m.id == pendingId) m.favorite = !m.favorite;
            updateChrome();
            return;
        }
        String done = requestCode == REQ_TRASH ? "Μεταφέρθηκε στον κάδο"
                : requestCode == REQ_RESTORE ? "Έγινε επαναφορά" : "Διαγράφηκε οριστικά";
        Toast.makeText(this, done, Toast.LENGTH_SHORT).show();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id != pendingId) continue;
            items.remove(i);
            full.remove(pendingId);
            if (items.isEmpty()) {
                finish();
                return;
            }
            pager.show(Math.min(pager.position(), items.size() - 1));
            onPageChanged(pager.position());
            return;
        }
    }

    // ---- video ----

    private void play(Media m) {
        videoBox.setVisibility(View.VISIBLE);
        systemBars(false);
        videoBox.play(m.uri);
        if (!single) interceptBack(true);
    }

    private void closeVideo() {
        videoBox.stop();
        videoBox.setVisibility(View.GONE);
        interceptBack(false);
        if (single) {
            finish();
            return;
        }
        systemBars(chrome);
    }

    // ---- layout ----

    private int dp(float v) {
        return Theme.dp(this, v);
    }

    private View buildUi() {
        final DismissLayout root = new DismissLayout(this, this); // black; see-through while swiping down
        stage = new FrameLayout(this); // what the glass bars blur
        pager = new Pager(this, this, this);
        stage.addView(pager);
        root.addView(stage);

        top = new Glass(this, 0);
        top.setSource(stage, 0xFF000000);
        top.setColors(0x59000000, 0xD9141518, 0);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = Theme.iconButton(this, R.drawable.ic_back, "Πίσω", 0xFFFFFFFF);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(48), dp(48));
        blp.setMargins(dp(4), dp(8), dp(4), dp(8));
        top.addView(back, blp);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(this);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setSingleLine(true);
        subtitle = new TextView(this);
        subtitle.setTextColor(0xCCEEF1F6);
        subtitle.setTextSize(13);
        subtitle.setSingleLine(true);
        titles.addView(title);
        titles.addView(subtitle);
        top.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        // opened from the camera: one tap to the whole library
        all = Theme.iconButton(this, R.drawable.ic_grid, "Όλες οι φωτογραφίες", 0xFFFFFFFF);
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ViewerActivity.this, MainActivity.class));
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(48), dp(48));
        alp.rightMargin = dp(8);
        top.addView(all, alp);
        root.addView(top, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // floating glass toolbar; updateChrome() shows the buttons that apply to the current item
        bottom = new Glass(this, dp(32));
        bottom.setSource(stage, 0xFF000000);
        bottom.setColors(0x66000000, 0xE6202226, 0x2EFFFFFF);
        bottom.setGravity(Gravity.CENTER);
        bottom.setPadding(dp(8), dp(8), dp(8), dp(8));
        share = addAction(bottom, R.drawable.ic_share, "Κοινοποίηση", new Runnable() {
            @Override
            public void run() {
                Actions.share(ViewerActivity.this, Collections.singletonList(current()));
            }
        });
        edit = addAction(bottom, R.drawable.ic_edit, "Επεξεργασία", new Runnable() {
            @Override
            public void run() {
                edit();
            }
        });
        fav = addAction(bottom, R.drawable.ic_heart, "Προσθήκη στα αγαπημένα", new Runnable() {
            @Override
            public void run() {
                Media m = current();
                Actions.favorite(ViewerActivity.this, REQ_FAV, one(), !m.favorite);
            }
        });
        restore = addAction(bottom, R.drawable.ic_restore, "Επαναφορά", new Runnable() {
            @Override
            public void run() {
                Actions.trash(ViewerActivity.this, REQ_RESTORE, one(), false);
            }
        });
        info = addAction(bottom, R.drawable.ic_info, "Πληροφορίες", new Runnable() {
            @Override
            public void run() {
                Actions.info(ViewerActivity.this, current());
            }
        });
        trash = addAction(bottom, R.drawable.ic_delete, "Μεταφορά στον κάδο", new Runnable() {
            @Override
            public void run() {
                Actions.trash(ViewerActivity.this, REQ_TRASH, one(), true);
            }
        });
        delete = addAction(bottom, R.drawable.ic_delete_forever, "Οριστική διαγραφή", new Runnable() {
            @Override
            public void run() {
                Actions.deleteForever(ViewerActivity.this, REQ_DELETE, one());
            }
        });
        root.addView(bottom, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

        videoBox = new VideoPlayer(this, new Runnable() {
            @Override
            public void run() {
                Toast.makeText(ViewerActivity.this, "Δεν παίζει αυτό το βίντεο", Toast.LENGTH_LONG).show();
                closeVideo();
            }
        });
        ImageView close = Theme.iconButton(this, R.drawable.ic_close, "Κλείσιμο βίντεο", 0xFFFFFFFF);
        close.setBackground(Theme.rounded(0x66000000, dp(24)));
        close.setForeground(Theme.ripple(0, dp(24), 0xFFFFFFFF));
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeVideo();
            }
        });
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.START);
        clp.setMargins(dp(8), dp(8), 0, 0);
        videoBox.controls().addView(close, clp);
        videoClose = close;
        videoBox.setVisibility(View.GONE);
        videoBox.setElevation(dp(16)); // above the bars
        root.addView(videoBox);

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                // ignoring visibility keeps the bars still while the system bars hide and show
                Insets i = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top.setPadding(i.left, i.top, i.right, 0);
                ((FrameLayout.LayoutParams) bottom.getLayoutParams()).bottomMargin = i.bottom + dp(20);
                bottom.requestLayout();
                videoBox.setInsets(i);
                return insets;
            }
        });
        return root;
    }

    private ImageView addAction(LinearLayout bar, int icon, String description, final Runnable run) {
        ImageView b = Theme.iconButton(this, icon, description, 0xFFFFFFFF);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (current() != null) run.run();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.leftMargin = lp.rightMargin = dp(4);
        bar.addView(b, lp);
        return b;
    }
}
