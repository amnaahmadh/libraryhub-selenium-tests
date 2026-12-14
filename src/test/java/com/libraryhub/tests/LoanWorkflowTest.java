package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.BookDetailPage;
import com.libraryhub.pages.CataloguePage;
import com.libraryhub.pages.MyLoansPage;
import com.libraryhub.pages.RegisterPage;
import com.libraryhub.support.TestData;

/**
 * Borrowing and returning: transactions that change two tables (loans, books.available_copies).
 * Each test registers a brand-new member, so earlier runs never affect the result, and returns
 * whatever it borrowed in {@link #returnOutstandingLoan()}.
 */
@DisplayName("6. Loan workflow (borrow and return)")
class LoanWorkflowTest extends BaseTest {

    private static final String BOOK = "The DevOps Handbook";
    private boolean onLoan;

    private BookDetailPage openBookAsNewMember() {
        new RegisterPage(driver()).open().register("Selenium Borrower", TestData.uniqueEmail(), TestData.STRONG_PASSWORD);
        return new CataloguePage(driver()).open().search(BOOK).openBook(BOOK);
    }

    @AfterEach
    void returnOutstandingLoan() {
        if (!onLoan) return;
        MyLoansPage loans = new MyLoansPage(driver()).open();
        if (loans.borrowedTitles().contains(BOOK)) loans.returnBook(BOOK);
    }

    @Test
    @DisplayName("TC29 Member borrows a book: copies decrease and the loan appears in My Loans")
    void memberBorrowsBook() {
        BookDetailPage book = openBookAsNewMember();
        int before = book.availableCopies();
        assertTrue(before > 0, "the test needs an available copy of " + BOOK);

        book.borrow();
        onLoan = true;
        assertAll(
                () -> assertTrue(book.successMessage().startsWith("You borrowed \"" + BOOK + "\""), book.successMessage()),
                () -> assertEquals(before - 1, book.availableCopies(), "one copy fewer is available"),
                () -> assertTrue(book.offersReturn(), "the borrower is offered 'Return book'"),
                () -> assertFalse(book.offersBorrow()));

        MyLoansPage loans = new MyLoansPage(driver()).open();
        assertAll(
                () -> assertEquals(java.util.List.of(BOOK), loans.borrowedTitles()),
                () -> assertEquals("On loan", loans.statusOf(BOOK)),
                () -> assertTrue(loans.slotsText().startsWith("1 of 3 loan slots used"), loans.slotsText()));
    }

    @Test
    @DisplayName("TC30 Member returns a book on time: no fine, copy available again")
    void memberReturnsBook() {
        BookDetailPage book = openBookAsNewMember();
        int bookId = book.bookId();
        int before = book.availableCopies();
        book.borrow();
        onLoan = true;

        MyLoansPage loans = new MyLoansPage(driver()).open().returnBook(BOOK);
        onLoan = false;
        assertAll(
                () -> assertEquals("/loans/my", loans.currentPath()),
                () -> assertEquals("\"" + BOOK + "\" returned on time. Thank you!", loans.successMessage()),
                () -> assertTrue(loans.statusOf(BOOK).startsWith("Returned"), loans.statusOf(BOOK)),
                () -> assertTrue(loans.slotsText().startsWith("0 of 3 loan slots used"), loans.slotsText()));

        BookDetailPage after = new BookDetailPage(driver()).open(bookId);
        assertEquals(before, after.availableCopies(), "the returned copy is available again");
    }
}
