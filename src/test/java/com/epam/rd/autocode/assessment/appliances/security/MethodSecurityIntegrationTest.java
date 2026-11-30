package com.epam.rd.autocode.assessment.appliances.security;

import com.epam.rd.autocode.assessment.appliances.dto.ApplianceDto;
import com.epam.rd.autocode.assessment.appliances.dto.ClientDto;
import com.epam.rd.autocode.assessment.appliances.dto.EmployeeDto;
import com.epam.rd.autocode.assessment.appliances.dto.ManufacturerDto;
import com.epam.rd.autocode.assessment.appliances.dto.OrderDto;
import com.epam.rd.autocode.assessment.appliances.dto.OrderRowDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ClientFilter;
import com.epam.rd.autocode.assessment.appliances.dto.filter.EmployeeFilter;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ManufacturerFilter;
import com.epam.rd.autocode.assessment.appliances.dto.filter.OrderFilter;
import com.epam.rd.autocode.assessment.appliances.exception.ResourceNotFoundException;
import com.epam.rd.autocode.assessment.appliances.model.Appliance;
import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.model.OrderRow;
import com.epam.rd.autocode.assessment.appliances.model.Orders;
import com.epam.rd.autocode.assessment.appliances.repository.ApplianceRepository;
import com.epam.rd.autocode.assessment.appliances.repository.CancelledOrderRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.OrdersRepository;
import com.epam.rd.autocode.assessment.appliances.service.ApplianceService;
import com.epam.rd.autocode.assessment.appliances.service.ClientService;
import com.epam.rd.autocode.assessment.appliances.service.EmployeeService;
import com.epam.rd.autocode.assessment.appliances.service.ManufacturerService;
import com.epam.rd.autocode.assessment.appliances.service.OrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The second security layer: method security on the service interfaces (@PreAuthorize / @PostAuthorize and the
 * custom "orderSecurity" expression). The services are called DIRECTLY here, with no controller and no URL rules in
 * between, so a mistake in the web layer could not hide a missing rule in the service layer.
 *
 * A user is "logged in" by putting an Authentication into the SecurityContext, exactly as the JWT filter does.
 * Seed data: 7 manufacturers, 7 appliances (Claw is id 1), 8 clients (Mercury id 1, Venus id 2), 4 employees
 * (Phobos id 1, Moon id 2); no orders at the start. Every test is rolled back.
 */
@SpringBootTest
@Transactional
class MethodSecurityIntegrationTest {

    @Autowired
    private ManufacturerService manufacturerService;
    @Autowired
    private ApplianceService applianceService;
    @Autowired
    private ClientService clientService;
    @Autowired
    private EmployeeService employeeService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private ApplianceRepository applianceRepository;
    @Autowired
    private OrdersRepository ordersRepository;
    @Autowired
    private CancelledOrderRepository cancelledOrderRepository;

    private final AppUserDetails phobos = new AppUserDetails(1L, "Phobos", "phobos@gmail.com", "HASH", "EMPLOYEE");
    private final AppUserDetails mercury = new AppUserDetails(1L, "Mercury", "mercury@gmail.com", "HASH", "CLIENT");
    private final AppUserDetails venus = new AppUserDetails(2L, "Venus", "venus@gmail.com", "HASH", "CLIENT");

    private static final Pageable PAGE = PageRequest.of(0, 10);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ---------- helpers ----------

    private void loginAs(AppUserDetails user) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
    }

    private void assertAccessDenied(Executable call) {
        assertThrows(AccessDeniedException.class, call);
    }

    /** Nobody is logged in at all: Spring Security refuses with an authentication or an access-denied error. */
    private void assertRefused(Executable call) {
        Throwable thrown = assertThrows(RuntimeException.class, call);
        assertTrue(thrown instanceof AccessDeniedException || thrown instanceof AuthenticationException,
                "expected a security exception but got " + thrown);
    }

    private Client clientNamed(String email) {
        return clientRepository.findByEmail(email).orElseThrow();
    }

    private Orders placeOrder(Client client, long applianceId, long quantity) {
        Appliance appliance = applianceRepository.findById(applianceId).orElseThrow();
        OrderRow row = new OrderRow();
        row.setAppliance(appliance);
        row.setNumber(quantity);
        row.setAmount(appliance.getPrice().multiply(BigDecimal.valueOf(quantity)));
        Orders order = new Orders();
        order.setClient(client);
        order.getOrderRowSet().add(row);
        return ordersRepository.saveAndFlush(order);
    }

    private OrderDto orderDto(Long clientId, long applianceId, long quantity) {
        OrderRowDto row = new OrderRowDto();
        row.setApplianceId(applianceId);
        row.setNumber(quantity);
        OrderDto dto = new OrderDto();
        dto.setClientId(clientId);
        dto.getRows().add(row);
        return dto;
    }

    /** Every service call that only employees may make. (The arguments never matter: a refusal comes first.) */
    private List<Executable> employeeOnlyCalls() {
        return List.of(
                () -> manufacturerService.search("", PAGE),
                () -> manufacturerService.findAll(),
                () -> manufacturerService.findById(1L),
                () -> manufacturerService.create(new ManufacturerDto(null, "ZZ")),
                () -> manufacturerService.update(1L, new ManufacturerDto(1L, "ZZ")),
                () -> manufacturerService.delete(1L),
                () -> manufacturerService.filter(new ManufacturerFilter(), PAGE),
                () -> employeeService.search("", PAGE),
                () -> employeeService.findById(1L),
                () -> employeeService.findByEmail("phobos@gmail.com"),
                () -> employeeService.create(new EmployeeDto()),
                () -> employeeService.update(1L, new EmployeeDto()),
                () -> employeeService.delete(4L),
                () -> employeeService.filter(new EmployeeFilter(), PAGE),
                () -> clientService.search("", PAGE),
                () -> clientService.findAll(),
                () -> clientService.findById(1L),
                () -> clientService.create(new ClientDto()),
                () -> clientService.update(1L, new ClientDto()),
                () -> clientService.delete(2L),
                () -> clientService.toggleBlocked(2L),
                () -> clientService.filter(new ClientFilter(), PAGE),
                () -> applianceService.create(new ApplianceDto()),
                () -> applianceService.update(1L, new ApplianceDto()),
                () -> applianceService.delete(1L),
                () -> orderService.findAll(PAGE),
                () -> orderService.approve(1L, "phobos@gmail.com"),
                () -> orderService.findAll(new OrderFilter(), PAGE));
    }

    // ---------- not logged in ----------

    @Test
    void withoutAnyLogin_everyProtectedCallIsRefused() {
        employeeOnlyCalls().forEach(this::assertRefused);
        assertRefused(() -> applianceService.findAll());
        assertRefused(() -> orderService.findById(1L));
        assertRefused(() -> orderService.isOwner(1L, "mercury@gmail.com"));
    }

    @Test
    void anAnonymousVisitor_isDeniedEverywhere() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        employeeOnlyCalls().forEach(this::assertAccessDenied);
        assertAccessDenied(() -> applianceService.findAll());
        assertAccessDenied(() -> orderService.findByClientEmail("mercury@gmail.com", PAGE));
    }

    @Test
    void aUserWithAnUnknownRole_isDeniedEverywhere() {
        loginAs(new AppUserDetails(1L, "Guest", "guest@x.com", "HASH", "GUEST"));

        employeeOnlyCalls().forEach(this::assertAccessDenied);
        assertAccessDenied(() -> applianceService.findAll());
        assertAccessDenied(() -> orderService.findById(1L));
    }

    // ---------- a client ----------

    @Test
    void aClient_isDeniedEveryEmployeeOnlyCall() {
        loginAs(mercury);

        employeeOnlyCalls().forEach(this::assertAccessDenied);
    }

    @Test
    void aClient_mayLookAtAppliances() {
        loginAs(mercury);

        assertEquals(7, applianceService.findAll().size());
        assertEquals(7L, applianceService.search("", PAGE).getTotalElements());
        assertEquals("Claw", applianceService.findById(1L).getName());
    }

    @Test
    void aClient_mayLookUpOnlyTheirOwnRecordByEmail() {
        loginAs(mercury);

        assertEquals("Mercury", clientService.findByEmail("mercury@gmail.com").getName());
        assertAccessDenied(() -> clientService.findByEmail("venus@gmail.com"));
    }

    // ---------- an employee ----------

    @Test
    void anEmployee_mayUseTheManagementServices() {
        loginAs(phobos);

        assertEquals(7, manufacturerService.findAll().size());
        assertEquals(8, clientService.findAll().size());
        assertEquals(4L, employeeService.search("", PAGE).getTotalElements());
        assertEquals("Venus", clientService.findByEmail("venus@gmail.com").getName());
        assertEquals("ZZ-Temp", manufacturerService.create(new ManufacturerDto(null, "ZZ-Temp")).getName());
    }

    // ---------- orders: who may read ----------

    @Test
    void aClient_mayOpenTheirOwnOrder() {
        Orders own = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        loginAs(mercury);

        assertEquals(1L, orderService.findById(own.getId()).getClientId());
    }

    @Test
    void aClient_mayNotOpenAnotherClientsOrder() {
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(mercury);

        assertAccessDenied(() -> orderService.findById(ofVenus.getId()));
    }

    @Test
    void aClient_openingAnOrderThatDoesNotExist_getsNotFound() {
        loginAs(mercury);

        assertThrows(ResourceNotFoundException.class, () -> orderService.findById(999999L));
    }

    @Test
    void anEmployee_mayOpenAnyOrder() {
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(phobos);

        assertEquals(2L, orderService.findById(ofVenus.getId()).getClientId());
    }

    @Test
    void aClient_listsOnlyTheirOwnOrders() {
        placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(mercury);

        assertEquals(1L, orderService.findByClientEmail("mercury@gmail.com", PAGE).getTotalElements());
        assertAccessDenied(() -> orderService.findByClientEmail("venus@gmail.com", PAGE));
    }

    @Test
    void anEmployee_listsAnyClientsOrders_andAllOrders() {
        placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(phobos);

        assertEquals(1L, orderService.findByClientEmail("venus@gmail.com", PAGE).getTotalElements());
        assertEquals(2L, orderService.findAll(PAGE).getTotalElements());
    }

    // ---------- orders: who may create ----------

    @Test
    void aClient_mayCreateAnOrderOnlyForThemselves() {
        loginAs(mercury);
        long before = ordersRepository.count();

        OrderDto created = orderService.create(orderDto(1L, 1, 2));

        assertEquals(1L, created.getClientId());
        assertAccessDenied(() -> orderService.create(orderDto(2L, 1, 2)));
        assertEquals(before + 1, ordersRepository.count(), "the refused order must not be saved");
    }

    @Test
    void anEmployee_mayCreateAnOrderForAnyClient() {
        loginAs(phobos);

        assertEquals(2L, orderService.create(orderDto(2L, 1, 1)).getClientId());
    }

    // ---------- orders: who may change or delete ----------

    @Test
    void aClient_mayChangeOnlyTheirOwnOrder() {
        Orders own = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(mercury);

        OrderDto updated = orderService.update(own.getId(), orderDto(null, 2, 3));
        assertEquals(2L, updated.getRows().get(0).getApplianceId());

        assertAccessDenied(() -> orderService.update(ofVenus.getId(), orderDto(null, 2, 3)));
        Appliance stillOrdered = ordersRepository.findByIdWithRows(ofVenus.getId()).orElseThrow()
                .getOrderRowSet().iterator().next().getAppliance();
        assertEquals(1L, stillOrdered.getId(), "the other client's order must be untouched");
    }

    @Test
    void aClient_mayDeleteOnlyTheirOwnOrder() {
        Orders own = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(mercury);

        orderService.delete(own.getId());
        assertFalse(ordersRepository.existsById(own.getId()));

        assertAccessDenied(() -> orderService.delete(ofVenus.getId()));
        assertTrue(ordersRepository.existsById(ofVenus.getId()));
    }

    @Test
    void anEmployee_mayChangeAndDeleteAnyOrder() {
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(phobos);

        assertEquals(2L, orderService.update(ofVenus.getId(), orderDto(null, 2, 1)).getRows().get(0).getApplianceId());
        orderService.delete(ofVenus.getId());
        assertFalse(ordersRepository.existsById(ofVenus.getId()));
    }

    // ---------- orders: approving ----------

    @Test
    void aClient_mayNeverApprove_notEvenTheirOwnOrder() {
        Orders own = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        loginAs(mercury);

        assertAccessDenied(() -> orderService.approve(own.getId(), "mercury@gmail.com"));
        assertAccessDenied(() -> orderService.approve(own.getId(), "phobos@gmail.com"));
        assertFalse(ordersRepository.findByIdWithRows(own.getId()).orElseThrow().getApproved());
    }

    @Test
    void anEmployee_approvesUnderTheirOwnEmail() {
        Orders order = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        loginAs(phobos);

        OrderDto approved = orderService.approve(order.getId(), "phobos@gmail.com");

        assertTrue(approved.getApproved());
        assertEquals("Phobos", approved.getEmployeeName());
    }

    @Test
    void anEmployee_cannotApproveInSomeoneElsesName() {
        Orders order = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        loginAs(phobos);

        assertAccessDenied(() -> orderService.approve(order.getId(), "moon@gmail.com"));
        assertFalse(ordersRepository.findByIdWithRows(order.getId()).orElseThrow().getApproved());
    }

    // ---------- orders: cancelling approved orders ----------

    @Test
    void aClient_mayCancelTheirOwnApprovedOrder() {
        Orders order = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        order.setApproved(true);
        ordersRepository.saveAndFlush(order);
        loginAs(mercury);

        OrderDto cancelled = orderService.cancel(order.getId());

        assertTrue(cancelled.getApproved());
        assertTrue(cancelled.getCancelled());
        assertTrue(cancelledOrderRepository.existsById(order.getId()));
        assertTrue(ordersRepository.existsById(order.getId()), "cancellation must preserve order history");
    }

    @Test
    void aClient_mayNotCancelAnotherClientsApprovedOrder() {
        Orders order = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        order.setApproved(true);
        ordersRepository.saveAndFlush(order);
        loginAs(mercury);

        assertAccessDenied(() -> orderService.cancel(order.getId()));
        assertFalse(cancelledOrderRepository.existsById(order.getId()));
    }

    @Test
    void anEmployee_mayCancelAnyClientsApprovedOrder() {
        Orders order = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        order.setApproved(true);
        ordersRepository.saveAndFlush(order);
        loginAs(phobos);

        assertTrue(orderService.cancel(order.getId()).getCancelled());
        assertTrue(cancelledOrderRepository.existsById(order.getId()));
    }

    @Test
    void aClient_mayNotCancelTheirPendingOrder() {
        Orders order = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        loginAs(mercury);

        assertThrows(com.epam.rd.autocode.assessment.appliances.exception.OrderNotApprovedException.class,
                () -> orderService.cancel(order.getId()));
        assertFalse(cancelledOrderRepository.existsById(order.getId()));
    }

    // ---------- the custom expression ----------

    @Test
    void isOwner_needsALogin_andAnswersCorrectly() {
        Orders own = placeOrder(clientNamed("mercury@gmail.com"), 1, 1);
        assertRefused(() -> orderService.isOwner(own.getId(), "mercury@gmail.com"));

        loginAs(phobos);
        assertTrue(orderService.isOwner(own.getId(), "mercury@gmail.com"));
        assertFalse(orderService.isOwner(own.getId(), "venus@gmail.com"));
    }

    @Test
    void aClientWhoseIdEqualsAnEmployeesId_isStillOnlyAClient() {
        // Mercury (client id 1) and Phobos (employee id 1) share an id: the role, not the id, decides.
        Orders ofVenus = placeOrder(clientNamed("venus@gmail.com"), 1, 1);
        loginAs(mercury);

        assertAccessDenied(() -> orderService.findById(ofVenus.getId()));
        assertAccessDenied(() -> manufacturerService.findAll());
    }

    // ---------- self-registration ----------

    private ClientDto registrationDto() {
        ClientDto dto = new ClientDto();
        dto.setName("Reg");
        dto.setEmail("reg@example.com");
        dto.setCard("1");
        dto.setPassword("Str0ng!Pass");
        dto.setConfirmPassword("Str0ng!Pass");
        return dto;
    }

    @Test
    void anAnonymousVisitor_mayRegister_andOnlyThat() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        ClientDto created = clientService.register(registrationDto());

        assertNotNull(created.getId());
        assertTrue(clientRepository.findByEmail("reg@example.com").isPresent());
        assertAccessDenied(() -> clientService.create(registrationDto()));
        assertAccessDenied(() -> clientService.findAll());
    }

    @Test
    void aLoggedInUser_cannotUseTheRegistrationMethod() {
        loginAs(mercury);
        assertAccessDenied(() -> clientService.register(registrationDto()));

        loginAs(phobos); // employees add clients with create(), which is a different method
        assertAccessDenied(() -> clientService.register(registrationDto()));
        assertEquals("Reg", clientService.create(registrationDto()).getName());
    }

    @Test
    void withoutAnyLogin_registerIsRefused() {
        assertRefused(() -> clientService.register(registrationDto()));
    }
}
