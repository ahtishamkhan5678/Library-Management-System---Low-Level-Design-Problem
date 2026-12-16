package com.airtribe.library.notification;

import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Patron;

/** Prints the message. An email or SMS notifier would implement the same interface. */
public class ConsoleNotifier implements ReservationObserver {

    @Override
    public void onBookReady(Patron patron, BookCopy copy) {
        System.out.println("[To " + patron.getName() + "] \"" + copy.getBook().getTitle()
                + "\" is ready to collect at " + copy.getBranch().getName() + ".");
    }
}
