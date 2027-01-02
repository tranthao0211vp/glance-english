package vn.tuvung.manhinhkhoa;

import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import android.widget.Toast;

import java.util.Locale;

/** Đọc to từ đang hiển thị và câu ví dụ, rồi tự tắt. */
public class SpeakService extends Service implements TextToSpeech.OnInitListener {
    private static final String LAST = "example";

    private TextToSpeech speech;
    private boolean ready;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (speech == null) {
            speech = new TextToSpeech(this, this);
        } else if (ready) {
            speak();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) {
            fail("Điện thoại chưa có bộ đọc giọng nói. Hãy cài “Speech Services by Google”.");
            return;
        }
        if (speech.setLanguage(Locale.US) < TextToSpeech.LANG_AVAILABLE) {
            fail("Bộ đọc giọng nói chưa có tiếng Anh. Hãy tải giọng tiếng Anh trong cài đặt.");
            return;
        }
        speech.setSpeechRate(0.85f);
        speech.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        speech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {}

            @Override
            public void onDone(String id) {
                if (LAST.equals(id)) {
                    Log.i("TuVung", "Đã đọc xong");
                    stopSelf();
                }
            }

            @Override
            public void onError(String id) {
                Log.e("TuVung", "Lỗi khi đọc: " + id);
                stopSelf();
            }
        });
        ready = true;
        speak();
    }

    private void speak() {
        Word word = Word.current(this);
        if (word.example.isEmpty()) {
            speech.speak(word.text, TextToSpeech.QUEUE_FLUSH, null, LAST);
            return;
        }
        speech.speak(word.text, TextToSpeech.QUEUE_FLUSH, null, "word");
        speech.playSilentUtterance(500, TextToSpeech.QUEUE_ADD, "pause");
        speech.speak(word.example, TextToSpeech.QUEUE_ADD, null, LAST);
    }

    private void fail(String message) {
        Log.e("TuVung", message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (speech != null) {
            speech.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
