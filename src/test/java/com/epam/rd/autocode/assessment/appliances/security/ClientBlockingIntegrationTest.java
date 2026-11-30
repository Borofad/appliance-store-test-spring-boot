package com.epam.rd.autocode.assessment.appliances.security;

import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.repository.BlockedClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.epam.rd.autocode.assessment.appliances.support.AuthTestSupport.authenticatedPost;
import static com.epam.rd.autocode.assessment.appliances.support.AuthTestSupport.loginAsEmployee;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClientBlockingIntegrationTest {

    private static final String RAW_PASSWORD = "Str0ng!Password1";
    private static final String JWT_COOKIE = "APPLIANCES_JWT";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final Pattern CSRF_FIELD = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private BlockedClientRepository blockedClientRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private Client client;
    private Cookie employeeCookie;
    private Cookie clientCookie;

    private record Csrf(Cookie cookie, String token) {
    }

    @BeforeEach
    void setUp() throws Exception {
        client = clientRepository.saveAndFlush(new Client(
                null, "BlockTarget", "blocktarget@example.com",
                passwordEncoder.encode(RAW_PASSWORD), "5555-6666"));

        employeeCookie = loginAsEmployee(mockMvc);
        clientCookie = loginWithRealCsrf(client.getEmail(), RAW_PASSWORD);
    }

    private Csrf fetchCsrf() throws Exception {
        MvcResult result = mockMvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        Cookie cookie = result.getResponse().getCookie(CSRF_COOKIE);
        assertNotNull(cookie, "rendering a form must set the CSRF cookie");
        Matcher matcher = CSRF_FIELD.matcher(result.getResponse().getContentAsString());
        assertTrue(matcher.find(), "the login form must contain the hidden _csrf field");
        return new Csrf(cookie, matcher.group(1));
    }

    private Cookie loginWithRealCsrf(String email, String password) throws Exception {
        Csrf csrf = fetchCsrf();
        MvcResult result = mockMvc.perform(post("/login")
                        .cookie(csrf.cookie())
                        .param("_csrf", csrf.token())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();
        Cookie jwt = result.getResponse().getCookie(JWT_COOKIE);
        assertNotNull(jwt);
        return jwt;
    }

    @Test
    void employeeBlocksClient_loginShowsBlockedMessage_andActiveJwtIsRejectedImmediately() throws Exception {
        // Active client can access protected endpoints
        mockMvc.perform(get("/appliances").cookie(clientCookie))
                .andExpect(status().isOk());

        // Employee blocks the client
        mockMvc.perform(authenticatedPost(mockMvc, employeeCookie, "/clients/" + client.getId() + "/toggle-block"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?blocked"));

        assertTrue(blockedClientRepository.existsById(client.getId()));

        // Existing JWT cookie is cleared and redirected to login; Bearer header returns 401
        mockMvc.perform(get("/appliances").cookie(clientCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(cookie().maxAge(JWT_COOKIE, 0));

        mockMvc.perform(get("/appliances")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clientCookie.getValue()))
                .andExpect(status().isUnauthorized());

        // Login attempt redirects to /login?blocked and sets no JWT cookie
        Csrf csrf = fetchCsrf();
        mockMvc.perform(post("/login")
                        .cookie(csrf.cookie())
                        .param("_csrf", csrf.token())
                        .param("email", client.getEmail())
                        .param("password", RAW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?blocked"))
                .andExpect(cookie().doesNotExist(JWT_COOKIE));

        // Login page shows localized blocked alert (English and Ukrainian)
        mockMvc.perform(get("/login").param("blocked", "").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("This email is blocked.")));

        mockMvc.perform(get("/login").param("blocked", "").param("lang", "uk"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\u0426\u044e \u0435\u043b\u0435\u043a\u0442\u0440\u043e\u043d\u043d\u0443 \u043f\u043e\u0448\u0442\u0443 \u0437\u0430\u0431\u043b\u043e\u043a\u043e\u0432\u0430\u043d\u043e.")));

        // Clients page displays Blocked status and Unblock button
        mockMvc.perform(get("/clients")
                        .param("query", client.getEmail())
                        .param("lang", "en")
                        .cookie(employeeCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Blocked")))
                .andExpect(content().string(containsString("Unblock")));
    }

    @Test
    void employeeUnblocksClient_loginAndAccessWorkAgain() throws Exception {
        mockMvc.perform(authenticatedPost(mockMvc, employeeCookie, "/clients/" + client.getId() + "/toggle-block"))
                .andExpect(redirectedUrl("/clients?blocked"));

        mockMvc.perform(authenticatedPost(mockMvc, employeeCookie, "/clients/" + client.getId() + "/toggle-block"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?unblocked"));

        assertFalse(blockedClientRepository.existsById(client.getId()));

        Cookie newJwt = loginWithRealCsrf(client.getEmail(), RAW_PASSWORD);
        mockMvc.perform(get("/appliances").cookie(newJwt))
                .andExpect(status().isOk());
    }

    @Test
    void clientCannotToggleBlockStatus_returnsForbidden() throws Exception {
        mockMvc.perform(authenticatedPost(mockMvc, clientCookie, "/clients/" + client.getId() + "/toggle-block"))
                .andExpect(status().isForbidden());

        assertFalse(blockedClientRepository.existsById(client.getId()));
    }
}