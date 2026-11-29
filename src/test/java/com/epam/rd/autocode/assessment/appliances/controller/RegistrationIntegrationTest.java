package com.epam.rd.autocode.assessment.appliances.controller;

import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.EmployeeRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.epam.rd.autocode.assessment.appliances.support.AuthTestSupport.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Self-registration end to end: the public page, validation messages, password hashing, the rule that a new account
 * is only ever a CLIENT, and logging in afterwards. Every test is rolled back.
 * Seed data: 8 clients (Mercury is id 1, mercury@gmail.com) and 4 employees (phobos@gmail.com, moon@gmail.com, ...).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistrationIntegrationTest {

    private static final Map<String, String> NEW_CLIENT = Map.of(
            "name", "New Client",
            "email", "new.client@example.com",
            "card", "7777-0000",
            "password", "Str0ng!Pass",
            "confirmPassword", "Str0ng!Pass");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ---------- helpers ----------

    /**
     * A registration POST sent by a visitor who is not logged in (with the CSRF cookie and field a browser would send).
     * Pairs of (field, value) given as overrides REPLACE the default value (a second .param() value would be ignored
     * or joined, so tests would lie).
     */
    private MockHttpServletRequestBuilder registration(String... overrides) throws Exception {
        Csrf csrf = fetchCsrf(mockMvc);
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post("/register")
                .cookie(csrf.cookie())
                .param("_csrf", csrf.token());
        Map<String, String> fields = new LinkedHashMap<>(NEW_CLIENT);
        for (int i = 0; i < overrides.length; i += 2) {
            fields.put(overrides[i], overrides[i + 1]);
        }
        fields.forEach((field, value) -> request.param(field, value));
        return request;
    }

    private String html(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    // ---------- the pages ----------

    @Test
    void registerPage_isPublic_andShowsTheForm() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("Registration")))
                .andExpect(content().string(containsString("type=\"password\"")))
                .andExpect(content().string(containsString("At least 8 characters")))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(not(containsString("action=\"/logout\""))));
    }

    @Test
    void registerPage_isTranslated() throws Exception {
        // the escapes spell the Ukrainian word for "Registration"
        mockMvc.perform(get("/register").param("lang", "uk"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\u0420\u0435\u0454\u0441\u0442\u0440\u0430\u0446\u0456\u044f")));
    }

    @Test
    void registerPage_forALoggedInUser_redirectsHome() throws Exception {
        mockMvc.perform(get("/register").cookie(loginAsClient(mockMvc)))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void theLoginPage_offersRegistration() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(content().string(containsString("href=\"/register\"")))
                .andExpect(content().string(containsString("No account yet?")));
    }

    @Test
    void theLoginPage_afterRegistering_showsTheSuccessMessage() throws Exception {
        mockMvc.perform(get("/login").param("registered", ""))
                .andExpect(content().string(containsString("Registration completed successfully")));
    }

    // ---------- registering ----------

    @Test
    void register_valid_createsAClientWithAHashedPassword_andSendsThemToTheLoginPage() throws Exception {
        mockMvc.perform(registration())
                .andExpect(redirectedUrl("/login?registered"));

        Client saved = clientRepository.findByEmail("new.client@example.com").orElseThrow();
        assertEquals("New Client", saved.getName());
        assertEquals("7777-0000", saved.getCard());
        assertNotEquals("Str0ng!Pass", saved.getPassword(), "the password must never be stored as plain text");
        assertTrue(saved.getPassword().startsWith("$2"), "BCrypt hash expected");
        assertTrue(passwordEncoder.matches("Str0ng!Pass", saved.getPassword()));
    }

    @Test
    void register_trimsTheEmail() throws Exception {
        mockMvc.perform(registration("email", "  spaced.client@example.com "))
                .andExpect(redirectedUrl("/login?registered"));

        assertTrue(clientRepository.findByEmail("spaced.client@example.com").isPresent());
    }

    @Test
    void register_thenTheNewClientCanLogIn() throws Exception {
        mockMvc.perform(registration()).andExpect(redirectedUrl("/login?registered"));

        Cookie cookie = login(mockMvc, "new.client@example.com", "Str0ng!Pass");

        mockMvc.perform(get("/").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("New Client")));
    }

    @Test
    void register_theNewAccountIsOnlyEverAClient() throws Exception {
        mockMvc.perform(registration()).andExpect(redirectedUrl("/login?registered"));
        Cookie cookie = login(mockMvc, "new.client@example.com", "Str0ng!Pass");

        mockMvc.perform(get("/clients").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/employees").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/manufacturers").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/appliances").cookie(cookie)).andExpect(status().isOk());
        mockMvc.perform(get("/orders").cookie(cookie)).andExpect(status().isOk());
    }

    @Test
    void register_ignoresAnythingThatIsNotOnTheForm() throws Exception {
        long clientsBefore = clientRepository.count();
        long employeesBefore = employeeRepository.count();

        mockMvc.perform(registration("id", "1", "role", "EMPLOYEE", "department", "hack", "approved", "true"))
                .andExpect(redirectedUrl("/login?registered"));

        assertEquals("Mercury", clientRepository.findById(1L).orElseThrow().getName(), "an id in the form must be ignored");
        assertEquals(clientsBefore + 1, clientRepository.count());
        assertEquals(employeesBefore, employeeRepository.count(), "no employee may be created by registering");
    }

    // ---------- validation ----------

    @Test
    void register_emptyForm_showsAnErrorOnEveryField_andCreatesNothing() throws Exception {
        long before = clientRepository.count();

        mockMvc.perform(registration("name", "", "email", "", "card", "", "password", "", "confirmPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("client", "name", "email", "card", "password"))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString("Password is required")));

        assertEquals(before, clientRepository.count());
    }

    @Test
    void register_weakPassword_isRejected() throws Exception {
        mockMvc.perform(registration("password", "abcdefg1", "confirmPassword", "abcdefg1"))
                .andExpect(model().attributeHasFieldErrors("client", "password"))
                .andExpect(content().string(containsString("8 to 64 characters")));

        assertTrue(clientRepository.findByEmail("new.client@example.com").isEmpty());
    }

    @Test
    void register_passwordsThatDoNotMatch_showTheErrorOnTheConfirmationField() throws Exception {
        mockMvc.perform(registration("confirmPassword", "Str0ng!Other"))
                .andExpect(model().attributeHasFieldErrors("client", "confirmPassword"))
                .andExpect(content().string(containsString("Passwords do not match")));
    }

    @Test
    void register_invalidEmail_isRejected() throws Exception {
        mockMvc.perform(registration("email", "not-an-email"))
                .andExpect(model().attributeHasFieldErrors("client", "email"))
                .andExpect(content().string(containsString("Please enter a valid email address")));
    }

    @Test
    void register_emailOfAnExistingClient_isRejected_ignoringCase() throws Exception {
        long before = clientRepository.count();

        mockMvc.perform(registration("email", "MERCURY@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("client", "email"))
                .andExpect(content().string(containsString("This email is already registered")));

        assertEquals(before, clientRepository.count());
    }

    @Test
    void register_emailOfAnEmployee_isRejected() throws Exception {
        mockMvc.perform(registration("email", "phobos@gmail.com"))
                .andExpect(model().attributeHasFieldErrors("client", "email"))
                .andExpect(content().string(containsString("This email is already registered")));
    }

    @Test
    void register_theSameEmailTwice_isRejectedTheSecondTime() throws Exception {
        mockMvc.perform(registration()).andExpect(redirectedUrl("/login?registered"));

        mockMvc.perform(registration())
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("client", "email"));
    }

    @Test
    void register_tooLongName_showsTheSizeError() throws Exception {
        mockMvc.perform(registration("name", "x".repeat(101)))
                .andExpect(model().attributeHasFieldErrors("client", "name"))
                .andExpect(content().string(containsString("Name must not exceed 100 characters")));
    }

    @Test
    void register_failedSubmit_neverSendsThePasswordsBackToTheBrowser() throws Exception {
        MvcResult result = mockMvc.perform(registration(
                        "password", "Aa1!Distinct-One", "confirmPassword", "Aa1!Distinct-Two"))
                .andExpect(status().isOk())
                .andReturn();

        assertFalse(html(result).contains("Distinct-One"));
        assertFalse(html(result).contains("Distinct-Two"));
    }

    @Test
    void register_errorsAreShownInUkrainian() throws Exception {
        // the escapes spell the first words of the Ukrainian "email is required" message
        mockMvc.perform(registration("email", "", "lang", "uk"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\u0415\u043b\u0435\u043a\u0442\u0440\u043e\u043d\u043d\u0430 \u043f\u043e\u0448\u0442\u0430")));
    }

    // ---------- protection ----------

    @Test
    void register_withoutCsrfToken_isForbidden() throws Exception {
        long before = clientRepository.count();

        mockMvc.perform(MockMvcRequestBuilders.post("/register")
                        .param("name", "New Client").param("email", "new.client@example.com")
                        .param("card", "1").param("password", "Str0ng!Pass").param("confirmPassword", "Str0ng!Pass"))
                .andExpect(status().isForbidden());

        assertEquals(before, clientRepository.count());
    }

    @Test
    void register_byALoggedInUser_createsNothing_andGoesHome() throws Exception {
        long before = clientRepository.count();
        MockHttpServletRequestBuilder request = authenticatedPost(mockMvc, loginAsClient(mockMvc), "/register");
        NEW_CLIENT.forEach((field, value) -> request.param(field, value));

        mockMvc.perform(request)
                .andExpect(redirectedUrl("/"));

        assertEquals(before, clientRepository.count());
    }
}
