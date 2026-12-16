package com.airtribe.library.notification;

import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Patron;

/** Observer pattern: told when a reserved book is ready to collect. */
public interface ReservationObserver {

    void onBookReady(Patron patron, BookCopy copy);
}
