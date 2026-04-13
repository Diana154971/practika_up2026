package ru.anikeeva.bookdepository;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookLab {
    private static BookLab sBookLab;
    private List<Book> mBooks;

    private BookLab(Context context) {
        mBooks = new ArrayList<>();
        // Добавляем тестовые книги
        for (int i = 0; i < 5; i++) {
            Book book = new Book();
            book.setTitle("Книга " + (i + 1));
            mBooks.add(book);
        }
    }

    public static BookLab get(Context context) {
        if (sBookLab == null) {
            sBookLab = new BookLab(context);
        }
        return sBookLab;
    }

    public List<Book> getBooks() {
        return mBooks;
    }

    public Book getBook(UUID id) {
        for (Book book : mBooks) {
            if (book.getId().equals(id)) {
                return book;
            }
        }
        return null;
    }

    public void addBook(Book book) {
        mBooks.add(book);
    }

    // Добавьте этот метод для удаления книги
    public void deleteBook(Book book) {
        mBooks.remove(book);
    }
}