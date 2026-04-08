package ru.anikeeva.bookdepository;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.fragment.app.Fragment;

public class BookFragment extends Fragment {

    private Book mBook;
    private EditText mTitleField;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Создаем новый объект книги
        mBook = new Book();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Заполняем макет фрагмента
        View view = inflater.inflate(R.layout.fragment_book, container, false);

        // Получаем ссылку на EditText
        mTitleField = view.findViewById(R.id.book_title);

        // Добавляем слушатель для отслеживания изменений текста
        mTitleField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Не используется
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Обновляем название книги при изменении текста
                mBook.setTitle(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Не используется
            }
        });

        return view;
    }
}
