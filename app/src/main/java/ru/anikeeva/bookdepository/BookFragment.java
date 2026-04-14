package ru.anikeeva.bookdepository;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class BookFragment extends Fragment {

    private static final String TAG = "BookFragment";
    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final int REQUEST_DATE = 0;

    private Book mBook;
    private EditText mTitleField;
    private Button mDateButton;
    private CheckBox mReadedCheckBox;
    private Button mReportButton;
    private Button mSearchButton; // Новая кнопка для поиска в браузере

    public static BookFragment newInstance(UUID bookId) {
        Bundle args = new Bundle();
        args.putSerializable(ARG_BOOK_ID, bookId);
        BookFragment fragment = new BookFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
        Log.d(TAG, "onCreate() вызван");

        UUID bookId = (UUID) getArguments().getSerializable(ARG_BOOK_ID);
        mBook = BookLab.get(getActivity()).getBook(bookId);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_item_delete_book) {
            // Удаляем книгу из BookLab
            BookLab.get(getActivity()).deleteBook(mBook);
            // Закрываем текущую активность
            getActivity().finish();
            return true;
        } else if (item.getItemId() == R.id.menu_item_share_report) {
            // Отправляем отчёт о книге
            String report = getBookReport();
            if (report != null && !report.isEmpty()) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, report);
                shareIntent.putExtra(Intent.EXTRA_SUBJECT,
                        getString(R.string.book_report_subject));
                startActivity(Intent.createChooser(shareIntent, getString(R.string.send_report)));
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView() вызван");
        View view = inflater.inflate(R.layout.fragment_book, container, false);

        mTitleField = view.findViewById(R.id.book_title);
        mTitleField.setText(mBook.getTitle());
        mTitleField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                mBook.setTitle(s.toString());
                Log.d(TAG, "Название книги: " + mBook.getTitle());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Кнопка для выбора даты
        mDateButton = view.findViewById(R.id.book_date);
        updateDate();
        mDateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentManager manager = getFragmentManager();
                DatePickerFragment dialog = DatePickerFragment
                        .newInstance(mBook.getDate());
                dialog.setTargetFragment(BookFragment.this, REQUEST_DATE);
                dialog.show(manager, DIALOG_DATE);
            }
        });

        mReadedCheckBox = view.findViewById(R.id.book_readed);
        mReadedCheckBox.setChecked(mBook.isReaded());
        mReadedCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mBook.setReaded(isChecked);
                Log.d(TAG, "Статус прочтения: " + isChecked);
            }
        });

        // Настройка кнопки отправки отчёта
        mReportButton = view.findViewById(R.id.book_report);
        if (mReportButton != null) {
            mReportButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Создаём неявный интент с действием ACTION_SEND
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("text/plain");
                    intent.putExtra(Intent.EXTRA_TEXT, getBookReport());
                    intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_report_subject));

                    // Проверяем, есть ли приложения для обработки интента
                    if (getActivity() != null) {
                        PackageManager packageManager = getActivity().getPackageManager();
                        if (intent.resolveActivity(packageManager) != null) {
                            // Создаём диалог выбора приложения
                            Intent chooserIntent = Intent.createChooser(intent, getString(R.string.send_report));
                            // Запускаем выбор
                            startActivity(chooserIntent);
                        } else {
                            // Сообщаем пользователю, что нет подходящих приложений
                            Toast.makeText(getActivity(),
                                    "Нет приложений для отправки сообщений",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });
        }

        // Новая кнопка для поиска книги в браузере
        mSearchButton = view.findViewById(R.id.book_search);
        if (mSearchButton != null) {
            mSearchButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    searchBookInBrowser();
                }
            });
        }

        return view;
    }

    private void searchBookInBrowser() {
        // Проверяем, что активность существует
        if (getActivity() == null) {
            return;
        }

        // Получаем название книги
        String bookTitle = mBook.getTitle();

        // Проверяем, что название не пустое
        if (bookTitle == null || bookTitle.trim().isEmpty()) {
            Toast.makeText(getActivity(),
                    "Сначала введите название книги",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Кодируем название книги для URL (заменяем пробелы на %20)
        String encodedTitle = Uri.encode(bookTitle.trim());

        // Формируем URL для поиска
        String searchUrl = "https://www.google.com/search?q=" + encodedTitle;
        Uri webPage = Uri.parse(searchUrl);

        // Создаём Intent для открытия браузера
        Intent intent = new Intent(Intent.ACTION_VIEW, webPage);

        // Проверяем, есть ли приложения для обработки Intent (браузер)
        PackageManager packageManager = getActivity().getPackageManager();
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent);
            Log.d(TAG, "Открыт поиск в браузере: " + searchUrl);
        } else {
            // Если нет браузера, показываем сообщение
            Toast.makeText(getActivity(),
                    "Не найдено приложение для открытия браузера",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        mDateButton.setText(sdf.format(mBook.getDate()));
    }

    private String getBookReport() {
        // Проверяем, что активность существует
        if (getActivity() == null) {
            return "";
        }

        // Определяем статус прочтения
        String readedString;
        if (mBook.isReaded()) {
            readedString = getString(R.string.book_report_readed);
        } else {
            readedString = getString(R.string.book_report_unreaded);
        }

        // Форматируем дату в удобочитаемый вид (используем android.text.format.DateFormat)
        String dateString = android.text.format.DateFormat
                .getDateFormat(getActivity())
                .format(mBook.getDate());

        // Формируем отчёт с использованием форматной строки
        String report = getString(R.string.book_report,
                mBook.getTitle(),
                dateString,
                readedString);

        return report;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK) {
            return;
        }
        if (requestCode == REQUEST_DATE) {
            Date date = (Date) data
                    .getSerializableExtra(DatePickerFragment.EXTRA_DATE);
            mBook.setDate(date);
            updateDate();
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        Log.d(TAG, "onStart() вызван");
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume() вызван");
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause() вызван");
        if (getActivity() != null) {
            BookLab.get(getActivity()).updateBook(mBook);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        Log.d(TAG, "onStop() вызван");
        if (mBook.getTitle() != null && !mBook.getTitle().isEmpty()) {
            Log.d(TAG, "Сохраненное название: " + mBook.getTitle());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "onDestroyView() вызван");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy() вызван");
    }

    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach() вызван");
    }
}