package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.BookFormPage;
import com.libraryhub.pages.HomePage;
import com.libraryhub.pages.LoginPage;
import com.libraryhub.pages.MyLoansPage;
import com.libraryhub.support.TestConfig;

@DisplayName("4. Access control")
class AccessControlTest extends BaseTest {

    @Test
    @DisplayName("TC20 Guest opening My Loans is sent to login and returned there after logging in")
    void guestIsRedirectedToLoginAndBack() {
        MyLoansPage loans = new MyLoansPage(driver()).open();
        assertAll(
                () -> assertEquals("/login", loans.currentPath()),
                () -> assertTrue(loans.currentUrl().contains("next=%2Floans%2Fmy"), loans.currentUrl()),
                () -> assertTrue(loans.errorMessages().contains("Please log in to continue."), loans.errorMessages()));

        LoginPage login = new LoginPage(driver()).loginAs(TestConfig.MEMBER_EMAIL, TestConfig.MEMBER_PASSWORD);
        assertAll(
                () -> assertEquals("/loans/my", login.currentPath(), "redirected back to the page first requested"),
                () -> assertEquals("My Loans | LibraryHub", login.pageTitle()));
    }

    @Test
    @DisplayName("TC21 Member is refused the admin dashboard with HTTP 403")
    void memberCannotOpenAdminDashboard() {
        loginAsMember();
        HomePage page = new HomePage(driver());
        driver().get(TestConfig.BASE_URL + "/admin");

        assertAll(
                () -> assertEquals("Forbidden | LibraryHub", page.pageTitle()),
                () -> assertEquals("403", page.errorCode()),
                () -> assertEquals("Administrator access is required.", page.leadText()));
    }

    @Test
    @DisplayName("TC22 Guest cannot open the Add Book form")
    void guestCannotAddBooks() {
        BookFormPage form = new BookFormPage(driver());
        driver().get(TestConfig.BASE_URL + "/books/new");

        assertAll(
                () -> assertEquals("/login", form.currentPath()),
                () -> assertTrue(form.currentUrl().contains("next=%2Fbooks%2Fnew"), form.currentUrl()));
    }
}
