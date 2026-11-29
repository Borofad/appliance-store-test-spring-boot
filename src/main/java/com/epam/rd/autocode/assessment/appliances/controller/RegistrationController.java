package com.epam.rd.autocode.assessment.appliances.controller;

import com.epam.rd.autocode.assessment.appliances.dto.ClientDto;
import com.epam.rd.autocode.assessment.appliances.security.AppUserDetails;
import com.epam.rd.autocode.assessment.appliances.service.ClientService;
import com.epam.rd.autocode.assessment.appliances.validation.ValidationGroups.OnCreate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Self-registration of new clients. The page is public (see SecurityConfig).
 *
 * - Only a CLIENT can be created this way: the service method is the one that always creates a client.
 * - Only these form fields are read; anything else a browser might send (an id, a role, ...) is ignored.
 * - The strong-password, matching-passwords and unique-email rules are the same as on the employee's "add client" form.
 * - After a successful registration the visitor is sent to the login page (no automatic login).
 * - Somebody who is already logged in has nothing to register: they are sent to the home page.
 */
@Slf4j
@Controller
@RequestMapping("/register")
@RequiredArgsConstructor
public class RegistrationController {

    static final String FORM_VIEW = "register";

    private final ClientService clientService;

    @InitBinder("client")
    void initBinder(WebDataBinder binder) {
        binder.setAllowedFields("name", "email", "card", "password", "confirmPassword");
        binder.registerCustomEditor(String.class, "email", new StringTrimmerEditor(true));
    }

    @GetMapping
    public String form(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (user != null) {
            return "redirect:/";
        }
        model.addAttribute("client", new ClientDto());
        return FORM_VIEW;
    }

    @PostMapping
    public String register(@Validated(OnCreate.class) @ModelAttribute("client") ClientDto dto,
                           BindingResult result,
                           @AuthenticationPrincipal AppUserDetails user,
                           Model model) {
        if (user != null) {
            return "redirect:/";
        }
        if (result.hasErrors()) {
            // never send the typed passwords back to the browser
            dto.setPassword(null);
            dto.setConfirmPassword(null);
            return FORM_VIEW;
        }
        clientService.register(dto);
        return "redirect:/login?registered";
    }
}
