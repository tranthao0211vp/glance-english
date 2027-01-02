package vn.tuvung.manhinhkhoa;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.Set;

/** Các lựa chọn của người dùng. */
final class Settings {
    static final int MAX_TIMES = 48;

    private Settings() {}

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    /** Chỉ chạy sau khi người dùng bấm "Lưu và áp dụng" lần đầu. */
    static boolean active(Context context) {
        return prefs(context).getBoolean("active", false);
    }

    static boolean wallpaper(Context context) {
        return prefs(context).getBoolean("wallpaper", true);
    }

    static boolean notification(Context context) {
        return prefs(context).getBoolean("notification", true);
    }

    /** Các nhóm từ bị bỏ chọn. Nhóm mới thêm vì vậy luôn được bật sẵn. */
    static Set<String> groupsOff(Context context) {
        return prefs(context).getStringSet("groupsOff", Collections.<String>emptySet());
    }

    /** Các chủ đề đang chọn. Trống nghĩa là học mọi chủ đề. */
    static Set<String> topics(Context context) {
        return prefs(context).getStringSet("topics", Collections.<String>emptySet());
    }

    static int timesPerDay(Context context) {
        return prefs(context).getInt("times", 6);
    }

    static int startHour(Context context) {
        return prefs(context).getInt("start", 7);
    }

    static int endHour(Context context) {
        return prefs(context).getInt("end", 22);
    }
}
