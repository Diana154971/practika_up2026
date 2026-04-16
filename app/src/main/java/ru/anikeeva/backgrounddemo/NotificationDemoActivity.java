package ru.anikeeva.backgrounddemo;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class NotificationDemoActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "demo_channel";
    private static final String CHANNEL_NAME = "Демонстрационный канал";
    private static final int NOTIFICATION_ID_SIMPLE = 1001;
    private static final int NOTIFICATION_ID_ACTION = 1002;
    private static final int NOTIFICATION_ID_PROGRESS = 1003;
    private static final int NOTIFICATION_ID_BIGTEXT = 1004;
    private static final int PERMISSION_REQUEST_CODE = 100;

    private NotificationManager mNotificationManager;
    private Handler mHandler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_demo);

        mNotificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        requestNotificationPermission();
        createNotificationChannel();
        initButtons();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Разрешение получено", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Разрешение не получено", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Канал для демонстрации уведомлений");
            channel.enableVibration(true);
            channel.setShowBadge(true);
            mNotificationManager.createNotificationChannel(channel);
        }
    }

    private void initButtons() {
        Button simpleButton = findViewById(R.id.simple_notification_button);
        Button actionButton = findViewById(R.id.action_notification_button);
        Button progressButton = findViewById(R.id.progress_notification_button);
        Button bigTextButton = findViewById(R.id.big_text_notification_button);
        Button cancelButton = findViewById(R.id.cancel_notification_button);

        simpleButton.setOnClickListener(v -> showSimpleNotification());
        actionButton.setOnClickListener(v -> showActionNotification());
        progressButton.setOnClickListener(v -> showProgressNotification());
        bigTextButton.setOnClickListener(v -> showBigTextNotification());
        cancelButton.setOnClickListener(v -> cancelAllNotifications());
    }

    private void showSimpleNotification() {
        Intent intent = new Intent(this, NotificationDemoActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📬 Простое уведомление")
                .setContentText("Это пример простого уведомления. Нажмите, чтобы открыть приложение.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        mNotificationManager.notify(NOTIFICATION_ID_SIMPLE, builder.build());
        Toast.makeText(this, "Простое уведомление отправлено", Toast.LENGTH_SHORT).show();
    }

    // === УВЕДОМЛЕНИЕ С ДЕЙСТВИЯМИ - ИСПРАВЛЕНО ===
    private void showActionNotification() {
        // Intent для открытия приложения при нажатии на само уведомление
        Intent mainIntent = new Intent(this, NotificationDemoActivity.class);
        PendingIntent mainPendingIntent = PendingIntent.getActivity(
                this, 0, mainIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Intent для кнопки "OK"
        Intent okIntent = new Intent(this, NotificationDemoActivity.class);
        okIntent.putExtra("action_result", "Нажата кнопка OK");
        PendingIntent okPendingIntent = PendingIntent.getActivity(
                this, 1, okIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Intent для кнопки "Отмена"
        Intent cancelIntent = new Intent(this, NotificationDemoActivity.class);
        cancelIntent.putExtra("action_result", "Нажата кнопка Отмена");
        PendingIntent cancelPendingIntent = PendingIntent.getActivity(
                this, 2, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("🔘 Уведомление с действиями")
                .setContentText("Выберите действие:")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(mainPendingIntent)  // При нажатии на уведомление
                .addAction(android.R.drawable.ic_menu_save, "✅ OK", okPendingIntent)
                .addAction(android.R.drawable.ic_menu_delete, "❌ Отмена", cancelPendingIntent)
                .setAutoCancel(true);

        mNotificationManager.notify(NOTIFICATION_ID_ACTION, builder.build());
        Toast.makeText(this, "Уведомление с действиями отправлено", Toast.LENGTH_SHORT).show();
    }

    // === УВЕДОМЛЕНИЕ С ПРОГРЕССОМ - ИСПРАВЛЕНО ===
    private void showProgressNotification() {
        // Создаём уведомление с прогресс-баром
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📥 Загрузка файла")
                .setContentText("Начинаем загрузку...")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setProgress(100, 0, false)
                .setOngoing(true);  // Фиксируем, чтобы нельзя было смахнуть

        mNotificationManager.notify(NOTIFICATION_ID_PROGRESS, builder.build());
        Toast.makeText(this, "Загрузка начата", Toast.LENGTH_SHORT).show();

        // Запускаем обновление прогресса
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    for (int progress = 0; progress <= 100; progress += 20) {
                        Thread.sleep(800);  // Пауза 0.8 секунды
                        final int currentProgress = progress;
                        mHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                updateProgressNotification(currentProgress);
                            }
                        });
                    }
                    // Загрузка завершена
                    mHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            showProgressCompleteNotification();
                        }
                    });
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void updateProgressNotification(int progress) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📥 Загрузка файла")
                .setContentText("Загружено " + progress + "%")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setProgress(100, progress, false)
                .setOngoing(true);

        mNotificationManager.notify(NOTIFICATION_ID_PROGRESS, builder.build());
    }

    private void showProgressCompleteNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("✅ Загрузка завершена")
                .setContentText("Файл успешно загружен!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setAutoCancel(true);

        mNotificationManager.notify(NOTIFICATION_ID_PROGRESS, builder.build());
    }

    // === БОЛЬШОЕ ТЕКСТОВОЕ УВЕДОМЛЕНИЕ - ИСПРАВЛЕНО ===
    private void showBigTextNotification() {
        String longText = "📄 Это очень длинный текст уведомления.\n\n" +
                "Обычное уведомление показывает только первую строку, " +
                "но если использовать BigTextStyle, можно показать весь текст.\n\n" +
                "Пользователь может РАЗВЕРНУТЬ уведомление (потянуть вниз или нажать на стрелку), " +
                "чтобы увидеть полное содержимое.\n\n" +
                "Это полезно для отображения подробных сообщений, логов или ошибок.\n\n" +
                "————————————\n" +
                "Дополнительная информация:\n" +
                "• Автор: BackgroundDemo\n" +
                "• Версия: 1.0\n" +
                "• Дата: " + java.time.LocalDate.now();

        // Важно: используем BigTextStyle
        NotificationCompat.BigTextStyle bigTextStyle = new NotificationCompat.BigTextStyle()
                .bigText(longText)
                .setBigContentTitle("📖 Большое уведомление")
                .setSummaryText("Для просмотра разверните ↓");

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📖 Уведомление с большим текстом")
                .setContentText(longText.substring(0, 45) + "... (разверните чтобы увидеть всё)")
                .setStyle(bigTextStyle)  // КЛЮЧЕВОЙ МОМЕНТ!
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        mNotificationManager.notify(NOTIFICATION_ID_BIGTEXT, builder.build());
        Toast.makeText(this, "Большое уведомление отправлено. РАЗВЕРНИТЕ его!", Toast.LENGTH_LONG).show();
    }

    private void cancelAllNotifications() {
        mNotificationManager.cancelAll();
        Toast.makeText(this, "Все уведомления отменены", Toast.LENGTH_SHORT).show();
    }
}