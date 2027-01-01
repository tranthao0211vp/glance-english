package vn.tuvung.manhinhkhoa;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Các nhóm từ vựng. Mỗi nhóm là một file trong assets/words (có sẵn), cộng với các từ người dùng
 * tự thêm, lưu trong bộ nhớ riêng của ứng dụng dưới cùng tên file.
 */
final class Groups {
    private static final String ASSET_DIR = "words";
    private static final String SUFFIX = ".txt";
    /** Tên hiển thị của các file có sẵn, vì tên file trong APK nên viết không dấu. */
    private static final Map<String, String> TITLES =
            Collections.singletonMap("1000-tu-thong-dung", "1000 từ thông dụng");

    private Groups() {}

    /** Tên mọi nhóm, xếp theo bảng chữ cái. */
    static Set<String> names(Context context) {
        Set<String> names = new TreeSet<>();
        addNames(names, builtIn(context));
        addNames(names, userDir(context).list());
        return names;
    }

    /** Các từ trong một nhóm. Một từ có thể có nhiều dòng, mỗi dòng một nghĩa. */
    static List<Word> words(Context context, String group) {
        return flatten(byText(context, group));
    }

    /** Từ người dùng thêm thay cho mọi nghĩa có sẵn của từ đó. */
    private static Map<String, List<Word>> byText(Context context, String group) {
        Map<String, List<Word>> words = new LinkedHashMap<>();
        try {
            for (String file : builtIn(context)) {
                if (title(file).equals(group)) {
                    words.putAll(read(context.getAssets().open(ASSET_DIR + "/" + file)));
                }
            }
            File added = userFile(context, group);
            if (added.exists()) {
                words.putAll(read(new FileInputStream(added)));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được nhóm " + group, e);
        }
        return words;
    }

    /**
     * Các từ của những nhóm đang chọn. Nếu không còn nhóm nào thì lấy tất cả. Từ có trong nhiều
     * nhóm chỉ lấy theo nhóm đứng sau.
     */
    static List<Word> selectedWords(Context context) {
        Set<String> off = Settings.groupsOff(context);
        Map<String, List<Word>> chosen = new LinkedHashMap<>();
        Map<String, List<Word>> all = new LinkedHashMap<>();
        for (String group : names(context)) {
            Map<String, List<Word>> words = byText(context, group);
            all.putAll(words);
            if (!off.contains(group)) {
                chosen.putAll(words);
            }
        }
        return flatten(chosen.isEmpty() ? all : chosen);
    }

    /** Thêm từ vào nhóm, thay cho các từ trùng đã thêm trước đó. Trả về số từ đã thêm. */
    static int add(Context context, String group, List<Word> words) throws IOException {
        File dir = userDir(context);
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Không tạo được thư mục lưu từ");
        }
        File file = userFile(context, group);
        Map<String, List<Word>> saved = file.exists()
                ? read(new FileInputStream(file)) : new LinkedHashMap<>();
        saved.putAll(group(words));
        // Ghi ra file tạm rồi mới thay, để không mất từ cũ nếu ghi dở.
        File temp = new File(dir, group + ".tmp");
        try (OutputStream out = new FileOutputStream(temp)) {
            for (Word word : flatten(saved)) {
                out.write((word.toLine() + "\n").getBytes(StandardCharsets.UTF_8));
            }
        }
        if (!temp.renameTo(file)) {
            throw new IOException("Không ghi được file từ");
        }
        return words.size();
    }

    static boolean hasAdded(Context context, String group) {
        return userFile(context, group).exists();
    }

    static void deleteAdded(Context context, String group) {
        userFile(context, group).delete();
    }

    static List<Word> parse(String text) {
        List<Word> words = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            Word word = Word.parse(line);
            if (word != null) {
                words.add(word);
            }
        }
        return words;
    }

    private static Map<String, List<Word>> read(InputStream stream) throws IOException {
        List<Word> words = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Word word = Word.parse(line);
                if (word != null) {
                    words.add(word);
                }
            }
        }
        return group(words);
    }

    /** Gom các nghĩa của cùng một từ. Dòng sau thay cho dòng trước nếu cùng nghĩa. */
    private static Map<String, List<Word>> group(List<Word> words) {
        Map<String, List<Word>> result = new LinkedHashMap<>();
        for (Word word : words) {
            List<Word> meanings = result.computeIfAbsent(key(word), k -> new ArrayList<>());
            meanings.removeIf(other -> other.meaning.equalsIgnoreCase(word.meaning));
            meanings.add(word);
        }
        return result;
    }

    private static List<Word> flatten(Map<String, List<Word>> words) {
        List<Word> result = new ArrayList<>();
        for (List<Word> meanings : words.values()) {
            result.addAll(meanings);
        }
        return result;
    }

    private static String key(Word word) {
        return word.text.toLowerCase(Locale.ROOT);
    }

    private static String[] builtIn(Context context) {
        try {
            return context.getAssets().list(ASSET_DIR);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được danh sách nhóm từ", e);
        }
    }

    private static void addNames(Set<String> names, String[] files) {
        if (files != null) {
            for (String file : files) {
                if (file.endsWith(SUFFIX)) {
                    names.add(title(file));
                }
            }
        }
    }

    private static String title(String file) {
        String name = file.endsWith(SUFFIX)
                ? file.substring(0, file.length() - SUFFIX.length()) : file;
        return TITLES.getOrDefault(name, name);
    }

    private static File userDir(Context context) {
        return new File(context.getFilesDir(), "words");
    }

    private static File userFile(Context context, String group) {
        return new File(userDir(context), group + SUFFIX);
    }
}
