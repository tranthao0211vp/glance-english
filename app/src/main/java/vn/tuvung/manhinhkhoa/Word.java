package vn.tuvung.manhinhkhoa;

import android.content.Context;
import android.content.SharedPreferences;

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

    String toLine() {
        return text + "|" + type + "|" + ipa + "|" + meaning + "|" + example;
    }

    /** Từ đang hiển thị. */
    static Word current(Context context) {
        SharedPreferences prefs = Settings.prefs(context);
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
        int next = prefs.getInt("position", 0) + 1;
        SharedPreferences.Editor editor = prefs.edit();
        if (next >= Groups.selectedWords(context).size()) {
            next = 0;
            editor.putLong("seed", System.currentTimeMillis());
        }
        editor.putInt("position", next).commit();
    }
}
