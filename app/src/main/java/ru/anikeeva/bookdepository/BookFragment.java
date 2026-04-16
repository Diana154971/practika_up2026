package ru.anikeeva.bookdepository;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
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
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

import android.Manifest;

public class BookFragment extends Fragment {

    private static final String TAG = "BookFragment";
    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final int REQUEST_DATE = 0;
    private static final int REQUEST_PHOTO = 1; // Новый код запроса для камеры
    private static final int REQUEST_CAMERA_PERMISSION = 2;

    private Book mBook;
    private File mPhotoFile; // Файл для фотографии

    private EditText mTitleField;
    private Button mDateButton;
    private CheckBox mReadedCheckBox;
    private Button mReportButton;
    private ImageView mPhotoButton; // Кнопка камеры
    private ImageView mPhotoView; // ImageView для отображения фото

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
        mPhotoFile = BookLab.get(getActivity()).getPhotoFile(mBook);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_item_delete_book) {
            BookLab.get(getActivity()).deleteBook(mBook);
            getActivity().finish();
            return true;
        } else if (item.getItemId() == R.id.menu_item_share_report) {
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

        mReadedCheckBox = view.findViewById(R.id.book_reader);
        mReadedCheckBox.setChecked(mBook.isReaded());
        mReadedCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mBook.setReaded(isChecked);
                Log.d(TAG, "Статус прочтения: " + isChecked);
            }
        });

        mReportButton = view.findViewById(R.id.book_report);
        if (mReportButton != null) {
            mReportButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("text/plain");
                    intent.putExtra(Intent.EXTRA_TEXT, getBookReport());
                    intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_report_subject));

                    if (getActivity() != null) {
                        PackageManager packageManager = getActivity().getPackageManager();
                        if (intent.resolveActivity(packageManager) != null) {
                            Intent chooserIntent = Intent.createChooser(intent, getString(R.string.send_report));
                            startActivity(chooserIntent);
                        } else {
                            Toast.makeText(getActivity(),
                                    "Нет приложений для отправки сообщений",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });
        }

        // ========== НАСТРОЙКА КАМЕРЫ ==========
        mPhotoButton = view.findViewById(R.id.book_camera);
        mPhotoView = view.findViewById(R.id.book_photo);

// Создаём интент для камеры
        final Intent captureImage = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        // Проверяем, можно ли сделать фото
        PackageManager packageManager = getActivity().getPackageManager();
        boolean canTakePhoto = mPhotoFile != null && captureImage.resolveActivity(packageManager) != null;

        if (canTakePhoto) {
            // Создаём URI для сохранения фото
            Uri uri;
            if (Build.VERSION.SDK_INT < 24) {
                uri = Uri.fromFile(mPhotoFile);
            } else {
                // ИСПРАВЛЕНО: используем строку вместо BuildConfig
                uri = FileProvider.getUriForFile(getActivity(),
                        "ru.anikeeva.bookdepository.provider",
                        mPhotoFile);
            }
            captureImage.putExtra(MediaStore.EXTRA_OUTPUT, uri);

            mPhotoButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Проверяем разрешение на камеру
                    if (ActivityCompat.checkSelfPermission(getActivity(),
                            Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(getActivity(),
                                new String[]{Manifest.permission.CAMERA},
                                REQUEST_CAMERA_PERMISSION);
                    } else {
                        startActivityForResult(captureImage, REQUEST_PHOTO);
                    }
                }
            });
        } else {
            // Если камера недоступна, отключаем кнопку
            mPhotoButton.setEnabled(false);
        }

        // Отображаем существующее фото (если есть)
        updatePhotoView();
        // ========== КОНЕЦ НАСТРОЙКИ КАМЕРЫ ==========

        return view;
    }

    private void updatePhotoView() {
        if (mPhotoFile == null || !mPhotoFile.exists()) {
            mPhotoView.setImageDrawable(null);
        } else {
            Bitmap bitmap = PictureUtils.getScaledBitmap(
                    mPhotoFile.getPath(), getActivity());
            mPhotoView.setImageBitmap(bitmap);
        }
    }

    private void updateDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        mDateButton.setText(sdf.format(mBook.getDate()));
    }

    private String getBookReport() {
        if (getActivity() == null) {
            return "";
        }

        String readedString;
        if (mBook.isReaded()) {
            readedString = getString(R.string.book_report_readed);
        } else {
            readedString = getString(R.string.book_report_unreaded);
        }

        String dateString = android.text.format.DateFormat
                .getDateFormat(getActivity())
                .format(mBook.getDate());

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
            Date date = (Date) data.getSerializableExtra(DatePickerFragment.EXTRA_DATE);
            mBook.setDate(date);
            updateDate();
        } else if (requestCode == REQUEST_PHOTO) {
            // Обновляем отображение фото после создания снимка
            updatePhotoView();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Разрешение получено - запускаем камеру заново
                Intent captureImage = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                Uri uri;
                if (Build.VERSION.SDK_INT < 24) {
                    uri = Uri.fromFile(mPhotoFile);
                } else {
                    // ИСПРАВЛЕНО: используем строку вместо BuildConfig
                    uri = FileProvider.getUriForFile(getActivity(),
                            "ru.anikeeva.bookdepository.provider",
                            mPhotoFile);
                }
                captureImage.putExtra(MediaStore.EXTRA_OUTPUT, uri);
                startActivityForResult(captureImage, REQUEST_PHOTO);
            } else {
                Toast.makeText(getActivity(),
                        "Для добавления фото требуется разрешение на камеру",
                        Toast.LENGTH_SHORT).show();
            }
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