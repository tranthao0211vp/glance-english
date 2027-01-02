package vn.tuvung.manhinhkhoa;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.DisplayMetrics;
import android.view.Display;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Đưa từ vựng ra màn hình khóa bằng hình nền và thông báo ghim. */
final class LockScreen {
    private static final String CHANNEL = "word";
    private static final int NOTIFICATION_ID = 1;
    private static final Object NOTIFICATION_LOCK = new Object();

    private static final int[][] BACKGROUNDS = {
            {0xFF14304F, 0xFF1F6F78},
            {0xFF2B2145, 0xFF6B3F69},
            {0xFF12372A, 0xFF3F7D58},
            {0xFF3B1F2B, 0xFF8C4A4A},
            {0xFF1B2A41, 0xFF45618A},
    };

    private LockScreen() {}

    /** Hiển thị từ hiện tại theo các cách đang bật. */
    static void show(Context context) throws IOException {
        Word word;
        // Thông báo đổi ngay, không phải chờ hình nền của lần bấm trước vẽ xong.
        synchronized (NOTIFICATION_LOCK) {
            word = Word.current(context);
            showNotification(context, word);
        }
        if (Settings.wallpaper(context)) {
            showWallpaper(context, word);
        }
    }

    private static synchronized void showWallpaper(Context context, Word word)
            throws IOException {
        // Khi bấm "Từ tiếp theo" nhiều lần liền, chỉ lần bấm cuối mới vẽ hình nền.
        if (word.toLine().equals(Word.current(context).toLine())) {
            WallpaperManager manager = WallpaperManager.getInstance(context);
            if (!manager.isWallpaperSupported() || !manager.isSetWallpaperAllowed()) {
                throw new IOException("Điện thoại không cho phép đổi hình nền");
            }
            Bitmap bitmap = draw(context, word);
            int id = manager.setBitmap(bitmap, null, false, WallpaperManager.FLAG_LOCK);
            bitmap.recycle();
            if (id == 0) {
                throw new IOException("Điện thoại từ chối đổi hình nền");
            }
        }
    }

    static void showNotification(Context context, Word word) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (!Settings.notification(context)) {
            manager.cancel(NOTIFICATION_ID);
            return;
        }

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    "Từ vựng trên màn hình khóa", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setSound(null, null);
            channel.enableVibration(false);
            channel.setShowBadge(false);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            manager.createNotificationChannel(channel);
            builder = new Notification.Builder(context, CHANNEL);
        } else {
            builder = new Notification.Builder(context);
        }

        PendingIntent open = PendingIntent.getActivity(context, 2,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // Từ Android 14, thông báo ghim vẫn vuốt đi được, nên cần hiện lại.
        PendingIntent repost = PendingIntent.getBroadcast(context, 3,
                new Intent(context, WordReceiver.class).setAction(WordReceiver.ACTION_REPOST),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Hai nút chỉ hiện khi kéo mở rộng thông báo, bấm được cả khi máy đang khóa.
        PendingIntent speak = PendingIntent.getService(context, 4,
                new Intent(context, SpeakService.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent next = PendingIntent.getBroadcast(context, 5,
                new Intent(context, WordReceiver.class).setAction(WordReceiver.ACTION_NEXT)
                        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle((word.text + "  " + word.ipa).trim())
                .setContentText(word.definition())
                .setStyle(new Notification.BigTextStyle().bigText(word.definition()
                        + (word.example.isEmpty() ? "" : "\nE.g. " + word.example)))
                .setColor(0xFF1F7A6D)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentIntent(open)
                .setDeleteIntent(repost)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(context, R.drawable.ic_notification),
                        "Nghe phát âm", speak).build())
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(context, R.drawable.ic_notification),
                        "Từ tiếp theo", next).build());
        manager.notify(NOTIFICATION_ID, builder.build());
    }

    private static Bitmap draw(Context context, Word word) {
        DisplayMetrics metrics = new DisplayMetrics();
        context.getSystemService(DisplayManager.class)
                .getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(metrics);
        int width = Math.min(metrics.widthPixels, metrics.heightPixels);
        int height = Math.max(metrics.widthPixels, metrics.heightPixels);

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        int[] colors = BACKGROUNDS[Math.floorMod(word.text.hashCode(), BACKGROUNDS.length)];
        Paint background = new Paint();
        background.setShader(new LinearGradient(0, 0, width, height,
                colors[0], colors[1], Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, background);

        int textWidth = (int) (width * 0.82f);
        // Phần trên dành cho đồng hồ, phần dưới dành cho nút mở khóa. Khi bật thông báo ghim
        // thì chữ nằm dưới ô thông báo để không bị che.
        float top = height * (Settings.notification(context) ? 0.59f : 0.47f);
        float available = height * 0.79f - top;

        // Thu nhỏ chữ cho tới khi vừa vùng hiển thị.
        float scale = 1f;
        List<StaticLayout> parts = layouts(word, width, textWidth, scale);
        float gap = width * 0.022f;
        while (totalHeight(parts, gap) > available && scale > 0.5f) {
            scale -= 0.05f;
            parts = layouts(word, width, textWidth, scale);
        }

        canvas.translate((width - textWidth) / 2f, top);
        for (StaticLayout part : parts) {
            part.draw(canvas);
            canvas.translate(0, part.getHeight() + gap);
        }
        return bitmap;
    }

    private static List<StaticLayout> layouts(Word word, int width, int textWidth, float scale) {
        float title = width * 0.115f * scale;
        // Từ dài phải nằm gọn trên một dòng.
        TextPaint measure = new TextPaint();
        measure.setTypeface(Typeface.DEFAULT_BOLD);
        measure.setTextSize(title);
        float measured = measure.measureText(word.text);
        if (measured > textWidth) {
            title *= textWidth / measured * 0.98f;
        }
        List<StaticLayout> parts = new ArrayList<>();
        parts.add(layout(word.text, title, Color.WHITE, Typeface.DEFAULT_BOLD, textWidth));
        String sound = (word.ipa + "   " + word.type).trim();
        if (!sound.isEmpty()) {
            parts.add(layout(sound, width * 0.05f * scale, 0xFFFFE3A3,
                    Typeface.DEFAULT, textWidth));
        }
        parts.add(layout(word.meaning, width * 0.05f * scale, Color.WHITE,
                Typeface.DEFAULT, textWidth));
        if (!word.example.isEmpty()) {
            parts.add(layout("“" + word.example + "”", width * 0.045f * scale, 0xFFE3EAF0,
                    Typeface.create(Typeface.DEFAULT, Typeface.ITALIC), textWidth));
        }
        return parts;
    }

    private static StaticLayout layout(String text, float size, int color, Typeface typeface,
            int width) {
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTypeface(typeface);
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0, 1.12f)
                .build();
    }

    private static float totalHeight(List<StaticLayout> parts, float gap) {
        float total = gap * (parts.size() - 1);
        for (StaticLayout part : parts) {
            total += part.getHeight();
        }
        return total;
    }
}
