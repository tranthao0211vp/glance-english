package vn.tuvung.manhinhkhoa;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Màn hình cài đặt duy nhất của ứng dụng. */
public class MainActivity extends Activity {
    private static final String MOMO_NUMBER = "0963621193";
    private static final String MOMO_PACKAGE = "com.mservice.momotransfer";
    private static final String YOUTUBE_URL = "https://www.youtube.com/@xzvp01";

    private static final int PICK_FILE = 2;
    private static final int MAX_FILE_BYTES = 2_000_000;

    private TextView wordView;
    private TextView detailView;
    private TextView statusView;
    private Switch wallpaperSwitch;
    private Switch notificationSwitch;
    private NumberPicker timesPicker;
    private NumberPicker startPicker;
    private NumberPicker endPicker;
    private Button saveButton;
    private Button nextButton;
    private LinearLayout groupList;
    private final Map<String, CheckBox> groupBoxes = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(20), dp(20), dp(32));

        wordView = text(page, 30, 0xFF1E3A5F);
        detailView = text(page, 16, 0xFF333333);
        nextButton = button(page, "Từ tiếp theo", v -> nextWord());
        button(page, "Nghe phát âm", v -> startService(new Intent(this, SpeakService.class)));

        heading(page, "Nhóm từ muốn học");
        groupList = new LinearLayout(this);
        groupList.setOrientation(LinearLayout.VERTICAL);
        page.addView(groupList);
        showGroups(Settings.groupsOff(this));
        button(page, "Thêm từ bằng cách dán", v -> pasteWords());
        button(page, "Thêm từ từ file .txt", v -> pickFile());

        heading(page, "Cách hiển thị");
        wallpaperSwitch = toggle(page, "Đổi hình nền màn hình khóa", Settings.wallpaper(this));
        notificationSwitch = toggle(page, "Thông báo ghim", Settings.notification(this));

        heading(page, "Lịch đổi từ");
        LinearLayout schedule = new LinearLayout(this);
        timesPicker = column(schedule, "Số lần mỗi ngày",
                picker(1, Settings.MAX_TIMES, Settings.timesPerDay(this)));
        startPicker = column(schedule, "Bắt đầu lúc", picker(0, 23, Settings.startHour(this)));
        endPicker = column(schedule, "Kết thúc lúc", picker(1, 24, Settings.endHour(this)));
        labelHours(startPicker);
        labelHours(endPicker);
        page.addView(schedule);

        saveButton = button(page, "Lưu và áp dụng", v -> save());
        statusView = text(page, 15, 0xFF1F7A6D);

        heading(page, "Nếu từ không tự đổi");
        text(page, 15, 0xFF333333).setText("Mở cài đặt ứng dụng, cho phép thông báo, "
                + "cho phép tự khởi chạy (nếu có) và đặt pin ở mức không hạn chế.");
        button(page, "Mở cài đặt ứng dụng", v -> startActivity(new Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null))));

        heading(page, "Ủng hộ tác giả");
        button(page, "Ủng hộ qua ví MoMo", v -> showMomo());
        button(page, "Xem và like kênh YouTube", v -> openYoutube());

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        Word word = Word.current(this);
        wordView.setText(word.text);
        detailView.setText(word.ipa + "   " + word.type + "\n\n" + word.meaning
                + "\n\nE.g. " + word.example);

        if (!Settings.active(this)) {
            statusView.setText("Chưa bật. Hãy bấm “Lưu và áp dụng”.");
        } else if (!Settings.wallpaper(this) && !Settings.notification(this)) {
            statusView.setText("Đang tắt cả hai cách hiển thị.");
        } else {
            String next = DateFormat.format("HH:mm dd/MM",
                    new Date(Scheduler.nextTime(this))).toString();
            String message = "Đang chạy. Lần đổi kế tiếp: khoảng " + next + ".";
            if (Settings.notification(this) && !getSystemService(NotificationManager.class)
                    .areNotificationsEnabled()) {
                message += "\nĐiện thoại đang chặn thông báo của ứng dụng này.";
            }
            statusView.setText(message);
        }
    }

    private void save() {
        // Ghi nhận số đang gõ dở trong ô chọn.
        timesPicker.clearFocus();
        startPicker.clearFocus();
        endPicker.clearFocus();
        if (endPicker.getValue() <= startPicker.getValue()) {
            toast("Giờ kết thúc phải sau giờ bắt đầu");
            return;
        }
        Set<String> off = groupsOffOnScreen();
        if (off.size() == groupBoxes.size()) {
            toast("Hãy chọn ít nhất một nhóm từ");
            return;
        }
        Settings.prefs(this).edit()
                .putStringSet("groupsOff", off)
                .putBoolean("active", true)
                .putBoolean("wallpaper", wallpaperSwitch.isChecked())
                .putBoolean("notification", notificationSwitch.isChecked())
                .putInt("times", timesPicker.getValue())
                .putInt("start", startPicker.getValue())
                .putInt("end", endPicker.getValue())
                .commit();
        Scheduler.schedule(this);

        if (notificationSwitch.isChecked() && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        update(false);
    }

    private void nextWord() {
        if (Settings.active(this)) {
            update(true);
        } else {
            Word.advance(this);
            refresh();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        LockScreen.showNotification(this, Word.current(this));
        refresh();
    }

    /** Vẽ hình nền mất một lúc nên phải chạy ngoài luồng giao diện. */
    private void update(boolean advance) {
        saveButton.setEnabled(false);
        nextButton.setEnabled(false);
        Context app = getApplicationContext();
        new Thread(() -> {
            String error = null;
            try {
                if (advance) {
                    Word.advance(app);
                }
                LockScreen.show(app);
            } catch (Exception e) {
                Log.e("TuVung", "Không cập nhật được từ", e);
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String message = error == null ? "Đã cập nhật màn hình khóa" : "Lỗi: " + error;
            runOnUiThread(() -> {
                saveButton.setEnabled(true);
                nextButton.setEnabled(true);
                refresh();
                toast(message);
            });
        }).start();
    }

    private Set<String> groupsOffOnScreen() {
        Set<String> off = new HashSet<>();
        for (Map.Entry<String, CheckBox> entry : groupBoxes.entrySet()) {
            if (!entry.getValue().isChecked()) {
                off.add(entry.getKey());
            }
        }
        return off;
    }

    private void showGroups(Set<String> off) {
        groupList.removeAllViews();
        groupBoxes.clear();
        for (String group : Groups.names(this)) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            CheckBox box = new CheckBox(this);
            box.setText(group + " (" + Groups.words(this, group).size() + " từ)");
            box.setTextSize(16);
            box.setChecked(!off.contains(group));
            row.addView(box, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            if (Groups.hasAdded(this, group)) {
                button(row, "Xóa từ đã thêm", v -> confirmDelete(group));
            }
            groupList.addView(row);
            groupBoxes.put(group, box);
        }
    }

    private void confirmDelete(String group) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa từ đã thêm vào nhóm " + group + "?")
                .setMessage("Chỉ xóa những từ bạn tự thêm. Từ có sẵn vẫn còn.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> {
                    Set<String> off = groupsOffOnScreen();
                    Groups.deleteAdded(this, group);
                    showGroups(off);
                    refresh();
                })
                .show();
    }

    private void pasteWords() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setMinLines(5);
        input.setMaxLines(10);
        input.setGravity(Gravity.TOP);
        input.setHint("travel|verb|/ˈtrævl/|to go to another place|I travel by train.");
        new AlertDialog.Builder(this)
                .setTitle("Dán từ, mỗi dòng một từ")
                .setMessage("Mẫu: từ|loại từ|IPA|nghĩa tiếng Anh|ví dụ")
                .setView(input)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tiếp tục",
                        (dialog, which) -> chooseGroup(input.getText().toString(), ""))
                .show();
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/*");
        try {
            startActivityForResult(intent, PICK_FILE);
        } catch (android.content.ActivityNotFoundException e) {
            toast("Điện thoại không có ứng dụng chọn file");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_FILE || result != RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }
        try {
            chooseGroup(readText(data.getData()), "");
        } catch (IOException | SecurityException e) {
            Log.e("TuVung", "Không đọc được file", e);
            toast("Không đọc được file: " + e.getMessage());
        }
    }

    private String readText(Uri uri) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("file trống");
            }
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) > 0) {
                bytes.write(buffer, 0, count);
                if (bytes.size() > MAX_FILE_BYTES) {
                    throw new IOException("file quá lớn");
                }
            }
        }
        byte[] raw = bytes.toByteArray();
        // Excel lưu "Unicode Text" theo UTF-16, Notepad lưu theo UTF-8.
        boolean utf16 = raw.length > 1 && (raw[0] & 0xFF) + (raw[1] & 0xFF) == 0xFF + 0xFE;
        Charset charset = utf16 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8;
        String text = new String(raw, charset);
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    /** Hỏi tên nhóm rồi lưu các dòng đúng mẫu. */
    private void chooseGroup(String text, String suggested) {
        List<Word> words = Groups.parse(text);
        if (words.isEmpty()) {
            toast("Không có dòng nào đúng mẫu: từ|loại từ|IPA|nghĩa|ví dụ");
            return;
        }
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("Ví dụ: A2, B1, Du lịch");
        name.setText(suggested);
        new AlertDialog.Builder(this)
                .setTitle("Thêm " + words.size() + " từ vào nhóm nào?")
                .setMessage("Gõ tên nhóm đã có để thêm vào nhóm đó, hoặc tên mới để tạo nhóm.")
                .setView(name)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Thêm", (dialog, which) -> {
                    String group = name.getText().toString()
                            .replaceAll("[\\\\/:*?\"<>|.]", " ").trim();
                    if (group.isEmpty()) {
                        toast("Chưa nhập tên nhóm");
                        chooseGroup(text, "");
                        return;
                    }
                    for (String existing : Groups.names(this)) {
                        if (existing.equalsIgnoreCase(group)) {
                            group = existing;
                        }
                    }
                    Set<String> off = groupsOffOnScreen();
                    try {
                        int count = Groups.add(this, group, words);
                        toast("Đã thêm " + count + " từ vào nhóm " + group);
                    } catch (IOException e) {
                        Log.e("TuVung", "Không lưu được từ", e);
                        toast("Không lưu được: " + e.getMessage());
                    }
                    showGroups(off);
                    refresh();
                })
                .show();
    }

    private void showMomo() {
        new AlertDialog.Builder(this)
                .setTitle("Ủng hộ qua ví MoMo")
                .setMessage("Số ví: " + MOMO_NUMBER + "\n\nTrong MoMo, chọn Chuyển tiền rồi dán số này. "
                        + "Hãy kiểm tra tên người nhận trước khi chuyển. Cảm ơn bạn!")
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Chép số và mở MoMo", (dialog, which) -> {
                    getSystemService(ClipboardManager.class)
                            .setPrimaryClip(ClipData.newPlainText("MoMo", MOMO_NUMBER));
                    Intent momo = getPackageManager().getLaunchIntentForPackage(MOMO_PACKAGE);
                    if (momo == null) {
                        toast("Đã chép số ví. Máy này chưa cài MoMo.");
                    } else {
                        toast("Đã chép số ví " + MOMO_NUMBER);
                        startActivity(momo);
                    }
                })
                .show();
    }

    private void openYoutube() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_URL)));
        } catch (android.content.ActivityNotFoundException e) {
            toast("Không mở được " + YOUTUBE_URL);
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Thêm một ô chọn số có nhãn phía trên. Các ô trong hàng rộng bằng nhau. */
    private NumberPicker column(LinearLayout row, String label, NumberPicker picker) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = text(column, 14, 0xFF333333);
        title.setText(label);
        title.setGravity(Gravity.CENTER);
        column.addView(picker, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(130)));
        row.addView(column, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return picker;
    }

    private TextView text(LinearLayout parent, int size, int color) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(4), 0, dp(4));
        parent.addView(view);
        return view;
    }

    private void heading(LinearLayout parent, String title) {
        TextView view = text(parent, 18, 0xFF1E3A5F);
        view.setText(title);
        view.setPadding(0, dp(24), 0, dp(4));
    }

    private Switch toggle(LinearLayout parent, String label, boolean checked) {
        Switch view = new Switch(this);
        view.setText(label);
        view.setTextSize(16);
        view.setChecked(checked);
        view.setPadding(0, dp(10), 0, dp(10));
        parent.addView(view);
        return view;
    }

    private NumberPicker picker(int min, int max, int value) {
        NumberPicker view = new NumberPicker(this);
        view.setMinValue(min);
        view.setMaxValue(max);
        view.setValue(value);
        view.setWrapSelectorWheel(false);
        return view;
    }

    private static void labelHours(NumberPicker picker) {
        String[] labels = new String[picker.getMaxValue() - picker.getMinValue() + 1];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = (picker.getMinValue() + i) + " giờ";
        }
        picker.setDisplayedValues(labels);
    }

    private Button button(LinearLayout parent, String label, View.OnClickListener action) {
        Button view = new Button(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setOnClickListener(action);
        parent.addView(view);
        return view;
    }
}
