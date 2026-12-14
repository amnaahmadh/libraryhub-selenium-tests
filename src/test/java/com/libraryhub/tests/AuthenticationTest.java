package com.libraryhub.tests;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.libraryhub.base.BaseTest;
import com.libraryhub.pages.LoginPage;
import com.libraryhub.pages.MyLoansPage;
import com.libraryhub.pages.RegisterPage;
import com.libraryhub.support.TestConfig;
import com.libraryhub.support.TestData;

@DisplayName("3. Authentication and registration")
class AuthenticationTest extends BaseTest {

    @Test
    @DisplayName("TC13 Admin login opens the admin dashboard")
    void adminLogin() {
        LoginPage page = loginAsAdmin();

        assertAll(
                () -> assertEquals("/admin", page.currentPath()),
                () -> assertEquals("Admin Dashboard | LibraryHub", page.pageTitle()),
                () -> assertEquals("Welcome back, Library Admin.", page.successMessage()),
                () -> assertTrue(page.navigationLinks().contains("Admin"), "admin sees the Admin menu"));
    }

    @Test
    @DisplayName("TC14 Member login shows the member's name and no Admin menu")
    void memberLogin() {
        LoginPage page = loginAsMember();

        assertAll(
                () -> assertEquals("/", page.currentPath()),
                () -> assertTrue(page.isLoggedIn()),
                () -> assertEquals("Demo Member", page.loggedInUserName()),
                () -> assertTrue(page.navigationLinks().contains("My Loans")),
                () -> assertFalse(page.navigationLinks().contains("Admin"), "a member must not see the Admin menu"));
    }

    @Test
    @DisplayName("TC15 Login with a wrong password is rejected with an error")
    void loginWithWrongPassword() {
        LoginPage page = new LoginPage(driver()).open().loginAs(TestConfig.MEMBER_EMAIL, "WrongPassword1");

        assertAll(
                () -> assertTrue(page.isDisplayed(), "still on the login page"),
                () -> assertTrue(page.errorMessages().contains("Invalid email or password."), page.errorMessages()),
                () -> assertEquals(TestConfig.MEMBER_EMAIL, page.prefilledEmail(), "e-mail is kept in the form"),
                () -> assertFalse(page.isLoggedIn()));
    }

    @Test
    @DisplayName("TC16 Logout ends the session and protected pages need a login again")
    void logoutEndsSession() {
        LoginPage afterLogout = loginAsMember().logout();
        assertAll(
                () -> assertEquals("/login", afterLogout.currentPath()),
                () -> assertFalse(afterLogout.isLoggedIn()),
                () -> assertTrue(afterLogout.navigationLinks().contains("Login")));

        MyLoansPage loans = new MyLoansPage(driver()).open();
        assertEquals("/login", loans.currentPath(), "My Loans must redirect to the login page after logout");
    }

    @Test
    @DisplayName("TC17 New member registers, is logged in and lands on the catalogue")
    void registerNewMember() {
        String name = "Selenium User " + TestData.uniqueSuffix();
        RegisterPage page = new RegisterPage(driver()).open().register(name, TestData.uniqueEmail(), TestData.STRONG_PASSWORD);

        assertAll(
                () -> assertEquals("/books", page.currentPath()),
                () -> assertEquals("Welcome, " + name + "! Your account has been created.", page.successMessage()),
                () -> assertTrue(page.isLoggedIn()),
                () -> assertEquals(name, page.loggedInUserName()));
    }

    @Test
    @DisplayName("TC18 Registration with mismatched passwords is rejected")
    void registerWithMismatchedPasswords() {
        RegisterPage page = new RegisterPage(driver()).open()
                .register("Mismatch User", TestData.uniqueEmail(), TestData.STRONG_PASSWORD, "Different2026");

        assertAll(
                () -> assertTrue(page.isFormDisplayed(), "registration form shown again"),
                () -> assertTrue(page.errorMessages().contains("Passwords do not match."), page.errorMessages()),
                () -> assertFalse(page.isLoggedIn()));
    }

    @Test
    @DisplayName("TC19 Registration with an e-mail that is already registered is rejected")
    void registerWithExistingEmail() {
        RegisterPage page = new RegisterPage(driver()).open()
                .register("Duplicate User", TestConfig.MEMBER_EMAIL, TestData.STRONG_PASSWORD);

        assertAll(
                () -> assertTrue(page.isFormDisplayed()),
                () -> assertTrue(page.errorMessages().contains("An account with this email already exists."), page.errorMessages()),
                () -> assertFalse(page.isLoggedIn()));
    }
}
