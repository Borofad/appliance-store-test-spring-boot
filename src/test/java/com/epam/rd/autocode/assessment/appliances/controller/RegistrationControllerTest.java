package com.epam.rd.autocode.assessment.appliances.controller;

import com.epam.rd.autocode.assessment.appliances.dto.ClientDto;
import com.epam.rd.autocode.assessment.appliances.security.AppUserDetails;
import com.epam.rd.autocode.assessment.appliances.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RegistrationControllerTest {

    @Mock
    private ClientService clientService;

    private RegistrationController controller;
    private Model model;

    private final AppUserDetails loggedInClient = new AppUserDetails(1L, "Mercury", "mercury@gmail.com", "HASH", "CLIENT");
    private final AppUserDetails loggedInEmployee = new AppUserDetails(1L, "Phobos", "phobos@gmail.com", "HASH", "EMPLOYEE");

    @BeforeEach
    void setUp() {
        controller = new RegistrationController(clientService);
        model = new ConcurrentModel();
    }

    private ClientDto registration() {
        ClientDto dto = new ClientDto();
        dto.setName("Anna");
        dto.setEmail("anna@x.com");
        dto.setCard("5326-0001");
        dto.setPassword("Str0ng!Pass");
        dto.setConfirmPassword("Str0ng!Pass");
        return dto;
    }

    private BindingResult cleanResult(ClientDto dto) {
        return new BeanPropertyBindingResult(dto, "client");
    }

    @Test
    void form_forAVisitor_showsAnEmptyRegistrationForm() {
        String view = controller.form(null, model);

        assertEquals("register", view);
        ClientDto shown = (ClientDto) model.getAttribute("client");
        assertNotNull(shown);
        assertNull(shown.getEmail());
    }

    @Test
    void form_forALoggedInUser_redirectsHome() {
        assertEquals("redirect:/", controller.form(loggedInClient, model));
        assertEquals("redirect:/", controller.form(loggedInEmployee, model));
    }

    @Test
    void register_valid_createsTheClient_andSendsTheVisitorToTheLoginPage() {
        ClientDto dto = registration();

        String view = controller.register(dto, cleanResult(dto), null, model);

        assertEquals("redirect:/login?registered", view);
        verify(clientService).register(dto);
    }

    @Test
    void register_withErrors_showsTheFormAgain_withoutSendingThePasswordsBack() {
        ClientDto dto = registration();
        BindingResult result = cleanResult(dto);
        result.rejectValue("email", "validation.user.email.unique");

        String view = controller.register(dto, result, null, model);

        assertEquals("register", view);
        assertNull(dto.getPassword());
        assertNull(dto.getConfirmPassword());
        verifyNoInteractions(clientService);
    }

    @Test
    void register_byALoggedInUser_createsNothing() {
        ClientDto dto = registration();

        assertEquals("redirect:/", controller.register(dto, cleanResult(dto), loggedInClient, model));
        assertEquals("redirect:/", controller.register(dto, cleanResult(dto), loggedInEmployee, model));

        verifyNoInteractions(clientService);
    }
}
