package vn.tuvung.manhinhkhoa;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Hẹn giờ đổi từ, chia đều số lần trong khoảng giờ đã chọn. */
final class Scheduler {
    private Scheduler() {}

    /** Thời điểm đổi từ kế tiếp, tính bằng mili giây. */
    static long nextTime(Context context) {
        long next = nextInHours(context);
        if (Word.today(context).isEmpty()) {
            return next;
        }
        // Các từ chọn riêng cho hôm nay hết hiệu lực lúc nửa đêm, nên đổi từ ngay lúc đó.
        Calendar midnight = Calendar.getInstance();
        midnight.add(Calendar.DAY_OF_YEAR, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);
        return Math.min(next, midnight.getTimeInMillis());
    }

    private static long nextInHours(Context context) {
        int times = Settings.timesPerDay(context);
        int start = Settings.startHour(context) * 60;
        int length = Settings.endHour(context) * 60 - start;
        long now = System.currentTimeMillis();
        for (int day = 0; day < 2; day++) {
            for (int i = 0; i < times; i++) {
                int minute = start + length * i / times;
                Calendar c = Calendar.getInstance();
                c.add(Calendar.DAY_OF_YEAR, day);
                c.set(Calendar.HOUR_OF_DAY, minute / 60);
                c.set(Calendar.MINUTE, minute % 60);
                c.set(Calendar.SECOND, 0);
                c.set(Calendar.MILLISECOND, 0);
                if (c.getTimeInMillis() > now) {
                    return c.getTimeInMillis();
                }
            }
        }
        return now + AlarmManager.INTERVAL_DAY;
    }

    static void schedule(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, 1,
                new Intent(context, WordReceiver.class).setAction(WordReceiver.ACTION_NEXT),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(pending);
        if (Settings.active(context)
                && (Settings.wallpaper(context) || Settings.notification(context))) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime(context), pending);
        }
    }
}
