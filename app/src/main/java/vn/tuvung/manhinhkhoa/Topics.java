package vn.tuvung.manhinhkhoa;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Chủ đề của các từ có sẵn, đọc từ assets/topics.txt. Mỗi dòng: từ|loại từ|chủ đề 1;chủ đề 2.
 * Dòng từ|loại từ|nghĩa|chủ đề đặt chủ đề riêng cho một nghĩa, và được ưu tiên, kể cả khi trống.
 * Từ người dùng tự thêm chỉ có chủ đề khi trùng từ và loại từ với một dòng trong file.
 */
final class Topics {
    private static final String FILE = "topics.txt";

    private static Map<String, Set<String>> cache;

    private Topics() {}

    static boolean matches(Context context, Word word, Set<String> chosen) {
        return chosen.isEmpty() || !Collections.disjoint(of(context, word), chosen);
    }

    /** Số từ của mỗi chủ đề trong danh sách đã cho, xếp theo bảng chữ cái tiếng Việt. */
    static Map<String, Integer> counts(Context context, List<Word> words) {
        Collator vietnamese = Collator.getInstance(new Locale("vi"));
        Map<String, Integer> counts = new TreeMap<>(vietnamese);
        for (Word word : words) {
            for (String topic : of(context, word)) {
                counts.merge(topic, 1, Integer::sum);
            }
        }
        return counts;
    }

    private static Set<String> of(Context context, Word word) {
        Map<String, Set<String>> all = all(context);
        Set<String> topics = all.get(key(word.text, word.type, word.meaning));
        if (topics == null) {
            topics = all.get(key(word.text, word.type));
        }
        return topics == null ? Collections.<String>emptySet() : topics;
    }

    private static synchronized Map<String, Set<String>> all(Context context) {
        if (cache == null) {
            Map<String, Set<String>> result = new HashMap<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    context.getAssets().open(FILE), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split("\\|", -1);
                    if (line.startsWith("#") || parts.length < 3 || parts.length > 4) {
                        continue;
                    }
                    String key = parts.length == 3 ? key(parts[0], parts[1])
                            : key(parts[0], parts[1], parts[2]);
                    Set<String> topics = result.computeIfAbsent(key, k -> new LinkedHashSet<>());
                    for (String topic : parts[parts.length - 1].split(";")) {
                        if (!topic.trim().isEmpty()) {
                            topics.add(topic.trim());
                        }
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Không đọc được danh sách chủ đề", e);
            }
            cache = result;
        }
        return cache;
    }

    private static String key(String... parts) {
        StringBuilder key = new StringBuilder();
        for (String part : parts) {
            key.append(part.trim().toLowerCase(Locale.ROOT)).append('|');
        }
        return key.toString();
    }
}
