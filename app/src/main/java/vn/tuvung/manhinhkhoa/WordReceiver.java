package vn.tuvung.manhinhkhoa;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Nhận báo thức đổi từ, nút "Từ tiếp theo", sự kiện khởi động máy và khi thông báo bị vuốt đi. */
public class WordReceiver extends BroadcastReceiver {
    static final String ACTION_NEXT = "vn.tuvung.manhinhkhoa.NEXT";
    static final String ACTION_REPOST = "vn.tuvung.manhinhkhoa.REPOST";

    @Override
    public void onReceive(Context receiverContext, Intent intent) {
        final Context context = receiverContext.getApplicationContext();
        final String action = intent.getAction();
        if (!Settings.active(context)) {
            return;
        }
        final PendingResult result = goAsync();
        new Thread(() -> {
            try {
                if (ACTION_NEXT.equals(action)) {
                    // Hẹn lần sau trước, để lỗi hiển thị không làm dừng lịch.
                    Scheduler.schedule(context);
                    Word.advance(context);
                    LockScreen.show(context);
                } else if (ACTION_REPOST.equals(action)) {
                    LockScreen.showNotification(context, Word.current(context));
                } else if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
                    // Bản mới có thể đổi cách vẽ hoặc danh sách từ, nên vẽ lại cả hình nền.
                    Scheduler.schedule(context);
                    LockScreen.show(context);
                } else {
                    Scheduler.schedule(context);
                    LockScreen.showNotification(context, Word.current(context));
                }
            } catch (Exception e) {
                Log.e("TuVung", "Không cập nhật được từ", e);
            } finally {
                result.finish();
            }
        }).start();
    }
}
