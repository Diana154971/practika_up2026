package ru.anikeeva.backgrounddemo;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Random;

public class BackgroundDemoActivity extends AppCompatActivity {

    // Таймер
    private TextView mTimerText;
    private Button mStartTimerButton;
    private Button mStopTimerButton;
    private Handler mHandler = new Handler();
    private int mSeconds = 0;
    private boolean mTimerRunning = false;

    // Фоновая загрузка (AsyncTask)
    private ProgressBar mProgressBar;
    private TextView mProgressText;
    private TextView mResultText;
    private Button mStartLoadingButton;
    private Button mCancelLoadingButton;  // Кнопка отмены загрузки
    private LoadingTask mLoadingTask;

    // Альтернативная фоновая загрузка (Thread + Handler)
    private SimpleBackgroundTask mSimpleTask;
    private boolean useSimpleTask = false;  // Переключатель между реализациями

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_background_demo);
        initTimerUI();
        initLoadingUI();
        initNavigationUI();  // Добавлена навигация к уведомлениям
    }

    // ==================== Таймер (Handler) ====================

    private void initTimerUI() {
        mTimerText = findViewById(R.id.timer_text);
        mStartTimerButton = findViewById(R.id.start_timer_button);
        mStopTimerButton = findViewById(R.id.stop_timer_button);

        mStartTimerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startTimer();
            }
        });

        mStopTimerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopTimer();
            }
        });
    }

    private void startTimer() {
        mTimerRunning = true;
        mSeconds = 0;
        mStartTimerButton.setEnabled(false);
        mStopTimerButton.setEnabled(true);
        runTimer();
    }

    private void runTimer() {
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                if (mTimerRunning) {
                    mSeconds++;
                    mTimerText.setText(mSeconds + " секунд");
                    mHandler.postDelayed(this, 1000);
                }
            }
        });
    }

    private void stopTimer() {
        mTimerRunning = false;
        mStartTimerButton.setEnabled(true);
        mStopTimerButton.setEnabled(false);
    }

    // ==================== Фоновая загрузка ====================

    private void initLoadingUI() {
        mProgressBar = findViewById(R.id.progress_bar);
        mProgressText = findViewById(R.id.progress_text);
        mResultText = findViewById(R.id.result_text);
        mStartLoadingButton = findViewById(R.id.start_loading_button);
        mCancelLoadingButton = findViewById(R.id.cancel_loading_button);

        mStartLoadingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLoading();
            }
        });

        mCancelLoadingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelLoading();
            }
        });

        // Изначально кнопка отмены отключена
        mCancelLoadingButton.setEnabled(false);
    }

    private void startLoading() {
        mStartLoadingButton.setEnabled(false);
        mCancelLoadingButton.setEnabled(true);
        mResultText.setText("");
        mResultText.setTextColor(getResources().getColor(android.R.color.black));
        mProgressBar.setProgress(0);
        mProgressText.setText("Прогресс: 0%");

        if (useSimpleTask) {
            // Используем альтернативную реализацию (Thread + Handler)
            mSimpleTask = new SimpleBackgroundTask();
            mSimpleTask.start();
        } else {
            // Используем AsyncTask (по умолчанию)
            mLoadingTask = new LoadingTask();
            mLoadingTask.execute(100);
        }
    }

    private void cancelLoading() {
        if (useSimpleTask) {
            if (mSimpleTask != null) {
                mSimpleTask.stop();
                mResultText.setText("Загрузка отменена пользователем");
                mStartLoadingButton.setEnabled(true);
                mCancelLoadingButton.setEnabled(false);
                mProgressBar.setProgress(0);
                mProgressText.setText("Прогресс: отменено");
            }
        } else {
            if (mLoadingTask != null && mLoadingTask.getStatus() == AsyncTask.Status.RUNNING) {
                mLoadingTask.cancel(true);
                mResultText.setText("Загрузка отменена пользователем");
                mStartLoadingButton.setEnabled(true);
                mCancelLoadingButton.setEnabled(false);
                mProgressBar.setProgress(0);
                mProgressText.setText("Прогресс: отменено");
            }
        }
    }

    // ==================== Навигация к уведомлениям ====================

    private void initNavigationUI() {
        Button btnOpenNotifications = findViewById(R.id.btn_open_notifications);
        btnOpenNotifications.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(BackgroundDemoActivity.this, NotificationDemoActivity.class);
                startActivity(intent);
            }
        });
    }

    // ==================== AsyncTask реализация ====================

    private class LoadingTask extends AsyncTask<Integer, Integer, String> {

        private Random mRandom = new Random();

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mResultText.setText("Начинаем загрузку...");
        }

        @Override
        protected String doInBackground(Integer... params) {
            int max = params[0];

            try {
                for (int i = 1; i <= max; i++) {
                    // Проверка на отмену
                    if (isCancelled()) {
                        return null;
                    }

                    // Эмулируем длительную операцию
                    Thread.sleep(100);

                    // Эмуляция случайной ошибки сети (15% шанс)
                    if (mRandom.nextInt(100) < 15) {
                        return "Ошибка сети: потеряно соединение с сервером";
                    }

                    // Публикуем прогресс
                    publishProgress(i, max);
                }
            } catch (InterruptedException e) {
                return "Загрузка прервана";
            }

            return "Загрузка завершена! Загружено " + max + " элементов";
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            int current = values[0];
            int total = values[1];
            int percent = (current * 100) / total;
            mProgressBar.setProgress(percent);
            mProgressText.setText("Прогресс: " + percent + "% (" + current + "/" + total + ")");
        }

        @Override
        protected void onPostExecute(String result) {
            mResultText.setText(result);
            mStartLoadingButton.setEnabled(true);
            mCancelLoadingButton.setEnabled(false);

            // Оформление сообщения об ошибке
            if (result != null && result.toLowerCase().contains("ошибка")) {
                mResultText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
        }

        @Override
        protected void onCancelled(String result) {
            super.onCancelled(result);
            mStartLoadingButton.setEnabled(true);
            mCancelLoadingButton.setEnabled(false);

            if (result != null) {
                mResultText.setText(result);
            } else {
                mResultText.setText("Загрузка отменена");
            }
            mProgressBar.setProgress(0);
            mProgressText.setText("Прогресс: отменено");
        }
    }

    // ==================== Альтернативная реализация (Thread + Handler) ====================

    private class SimpleBackgroundTask {
        private Thread mThread;
        private boolean mRunning = false;

        public void start() {
            mRunning = true;
            mThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    Random random = new Random();

                    for (int i = 1; i <= 100 && mRunning; i++) {
                        final int progress = i;

                        // Проверка на случайную ошибку (15% шанс)
                        if (random.nextInt(100) < 15) {
                            mHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    mResultText.setText("Ошибка сети: потеряно соединение с сервером");
                                    mResultText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                                    mStartLoadingButton.setEnabled(true);
                                    mCancelLoadingButton.setEnabled(false);
                                    mProgressBar.setProgress(0);
                                    mProgressText.setText("Прогресс: ошибка");
                                }
                            });
                            return;
                        }

                        // Обновляем UI через Handler
                        mHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                mProgressBar.setProgress(progress);
                                mProgressText.setText("Прогресс: " + progress + "%");
                            }
                        });

                        try {
                            Thread.sleep(50);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }

                    // По завершении (если не было ошибки и не отменено)
                    if (mRunning) {
                        mHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                mResultText.setText("Загрузка завершена! Загружено 100 элементов");
                                mResultText.setTextColor(getResources().getColor(android.R.color.black));
                                mStartLoadingButton.setEnabled(true);
                                mCancelLoadingButton.setEnabled(false);
                            }
                        });
                    }
                }
            });
            mThread.start();
        }

        public void stop() {
            mRunning = false;
            if (mThread != null) {
                mThread.interrupt();
            }
        }
    }

    // ==================== Жизненный цикл ====================

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Останавливаем таймер
        mTimerRunning = false;

        // Отменяем AsyncTask
        if (mLoadingTask != null && mLoadingTask.getStatus() == AsyncTask.Status.RUNNING) {
            mLoadingTask.cancel(true);
        }

        // Останавливаем SimpleBackgroundTask
        if (mSimpleTask != null) {
            mSimpleTask.stop();
        }
    }
}