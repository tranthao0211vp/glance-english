package vn.tuvung.manhinhkhoa;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Một từ vựng và việc chọn từ đang hiển thị. */
final class Word {
    final String text;
    final String type;
    final String ipa;
    final String meaning;
    final String example;

    private Word(String[] p) {
        text = p[0].trim();
        type = p[1].trim();
        ipa = p[2].trim();
        meaning = p[3].trim();
        example = p[4].trim();
    }

    /**
     * Đọc một dòng "từ|loại từ|IPA|nghĩa|ví dụ". Dấu ngăn cách có thể là Tab, để dán được từ
     * Excel. Trả về null nếu dòng không đúng mẫu.
     */
    static Word parse(String line) {
        if (line.startsWith("#")) {
            return null;
        }
        String[] parts = line.split(line.indexOf('|') >= 0 ? "\\|" : "\t");
        if (parts.length != 5) {
            return null;
        }
        for (String part : parts) {
            if (part.trim().isEmpty()) {
                return null;
            }
        }
        return new Word(parts);
    }

    /** Từ người dùng tự điền cho hôm nay. Chỉ cần có từ và nghĩa, các phần khác có thể trống. */
    static Word custom(String text, String type, String ipa, String meaning, String example) {
        return new Word(new String[] {text, type, ipa, meaning, example});
    }

    /** Loại từ và nghĩa trên một dòng. */
    String definition() {
        return type.isEmpty() ? meaning : "(" + type + ") " + meaning;
    }

    String toLine() {
        return text + "|" + type + "|" + ipa + "|" + meaning + "|" + example;
    }

    /** Từ đang hiển thị. */
    static Word current(Context context) {
        SharedPreferences prefs = Settings.prefs(context);
        List<Word> today = today(context);
        if (!today.isEmpty()) {
            return today.get(prefs.getInt("todayPosition", 0) % today.size());
        }
        long seed = prefs.getLong("seed", 0);
        if (seed == 0) {
            seed = System.currentTimeMillis();
            prefs.edit().putLong("seed", seed).putInt("position", 0).commit();
        }
        List<Word> words = Groups.selectedWords(context);
        Collections.shuffle(words, new Random(seed));
        return words.get(prefs.getInt("position", 0) % words.size());
    }

    /** Chuyển sang từ kế tiếp. Hết danh sách thì trộn lại thứ tự. */
    static synchronized void advance(Context context) {
        SharedPreferences prefs = Settings.prefs(context);
        int todaySize = today(context).size();
        if (todaySize > 0) {
            // Vị trí riêng, để hôm sau học tiếp từ chỗ cũ trong nhóm từ.
            int position = (prefs.getInt("todayPosition", 0) + 1) % todaySize;
            prefs.edit().putInt("todayPosition", position).commit();
            return;
        }
        int next = prefs.getInt("position", 0) + 1;
        SharedPreferences.Editor editor = prefs.edit();
        if (next >= Groups.selectedWords(context).size()) {
            next = 0;
            editor.putLong("seed", System.currentTimeMillis());
        }
        editor.putInt("position", next).commit();
    }

    /** Các từ người dùng chọn riêng cho hôm nay. Sang ngày mới thì danh sách này hết hiệu lực. */
    static List<Word> today(Context context) {
        SharedPreferences prefs = Settings.prefs(context);
        List<Word> words = new ArrayList<>();
        if (prefs.getInt("todayDay", 0) != dayNumber()) {
            return words;
        }
        for (String line : prefs.getString("todayWords", "").split("\n")) {
            String[] parts = line.split("\\|", -1);
            if (parts.length == 5) {
                words.add(new Word(parts));
            }
        }
        return words;
    }

    /** Đặt các từ cho hôm nay. Danh sách trống nghĩa là học như bình thường. */
    static synchronized void setToday(Context context, List<Word> words) {
        StringBuilder lines = new StringBuilder();
        for (Word word : words) {
            lines.append(word.toLine()).append('\n');
        }
        Settings.prefs(context).edit()
                .putInt("todayDay", dayNumber())
                .putString("todayWords", lines.toString())
                .putInt("todayPosition", 0)
                .commit();
    }

    private static int dayNumber() {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR);
    }
}
