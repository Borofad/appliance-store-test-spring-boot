package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.model.Appliance;
import com.epam.rd.autocode.assessment.appliances.model.BlockedClient;
import com.epam.rd.autocode.assessment.appliances.model.CancelledOrder;
import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.model.Employee;
import com.epam.rd.autocode.assessment.appliances.model.Manufacturer;
import com.epam.rd.autocode.assessment.appliances.model.OrderRow;
import com.epam.rd.autocode.assessment.appliances.model.Orders;
import com.epam.rd.autocode.assessment.appliances.repository.ApplianceRepository;
import com.epam.rd.autocode.assessment.appliances.repository.BlockedClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.CancelledOrderRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.EmployeeRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ManufacturerRepository;
import com.epam.rd.autocode.assessment.appliances.repository.OrdersRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static com.epam.rd.autocode.assessment.appliances.support.AuthTestSupport.loginAsClient;
import static com.epam.rd.autocode.assessment.appliances.support.AuthTestSupport.loginAsEmployee;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SpecificationFilteringIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ApplianceRepository applianceRepository;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private ManufacturerRepository manufacturerRepository;
    @Autowired
    private OrdersRepository ordersRepository;
    @Autowired
    private BlockedClientRepository blockedClientRepository;
    @Autowired
    private CancelledOrderRepository cancelledOrderRepository;

    private Cookie employee; // Phobos (id 1)
    private Cookie mercury;  // Mercury (id 1)

    @BeforeEach
    void logIn() throws Exception {
        employee = loginAsEmployee(mockMvc);
        mercury = loginAsClient(mockMvc);
    }

    private Orders createOrder(Client client, Employee approver, boolean approved, long applianceId) {
        Appliance appliance = applianceRepository.findById(applianceId).orElseThrow();
        OrderRow row = new OrderRow();
        row.setAppliance(appliance);
        row.setNumber(1L);
        row.setAmount(appliance.getPrice());
        Orders order = new Orders();
        order.setClient(client);
        order.setEmployee(approver);
        order.setApproved(approved);
        order.getOrderRowSet().add(row);
        return ordersRepository.saveAndFlush(order);
    }

    // ---------- Appliances ----------

    @Test
    void appliances_filterByCategoryPowerTypeManufacturerAndPriceRange() throws Exception {
        Appliance claw = applianceRepository.findById(1L).orElseThrow();

        mockMvc.perform(get("/appliances")
                        .param("manufacturerName", claw.getManufacturer().getName().substring(0, 3).toLowerCase())
                        .param("category", claw.getCategory().name())
                        .param("powerType", claw.getPowerType().name())
                        .param("minPower", String.valueOf(claw.getPower() - 10))
                        .param("maxPower", String.valueOf(claw.getPower() + 10))
                        .param("minPrice", claw.getPrice().subtract(new BigDecimal("0.01")).toPlainString())
                        .param("maxPrice", claw.getPrice().add(new BigDecimal("0.01")).toPlainString())
                        .cookie(mercury))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Claw")))
                .andExpect(content().string(not(containsString("Halo"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    @Test
    void appliances_filterByNameAndModel_preservesFiltersInPaginationLinks() throws Exception {
        MvcResult result = mockMvc.perform(get("/appliances")
                        .param("minPrice", "1.00")
                        .param("size", "5")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(model().attribute("page", hasProperty("totalPages", is(2))))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertTrue(html.contains("minPrice=1.00"), "pagination and sort links must preserve active filter params");
        assertTrue(html.contains("page=1"));
    }

    // ---------- Orders ----------

    @Test
    void orders_filterByStatusClientEmployeeAndAppliance_forEmployee() throws Exception {
        Client mercuryClient = clientRepository.findByEmail("mercury@gmail.com").orElseThrow();
        Client venusClient = clientRepository.findByEmail("venus@gmail.com").orElseThrow();
        Employee phobos = employeeRepository.findByEmail("phobos@gmail.com").orElseThrow();
        Employee moon = employeeRepository.findByEmail("moon@gmail.com").orElseThrow();

        Orders pending = createOrder(mercuryClient, null, false, 1L);        // Claw
        Orders approved = createOrder(venusClient, phobos, true, 2L);        // Bane
        Orders cancelled = createOrder(venusClient, moon, true, 3L);         // Ecu
        cancelledOrderRepository.saveAndFlush(new CancelledOrder(cancelled.getId()));

        mockMvc.perform(get("/orders").param("status", "PENDING").cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/orders/" + pending.getId())))
                .andExpect(content().string(not(containsString("/orders/" + approved.getId()))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));

        mockMvc.perform(get("/orders").param("status", "APPROVED").cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/orders/" + approved.getId())))
                .andExpect(content().string(not(containsString("/orders/" + cancelled.getId()))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));

        mockMvc.perform(get("/orders")
                        .param("status", "CANCELLED")
                        .param("clientName", "ven")
                        .param("employeeName", "moo")
                        .param("applianceName", "ecu")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/orders/" + cancelled.getId())))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    @Test
    void orders_clientCannotSeeOtherClientsOrdersUsingClientNameFilter() throws Exception {
        Client mercuryClient = clientRepository.findByEmail("mercury@gmail.com").orElseThrow();
        Client venusClient = clientRepository.findByEmail("venus@gmail.com").orElseThrow();

        Orders own = createOrder(mercuryClient, null, false, 1L);
        Orders other = createOrder(venusClient, null, false, 1L);

        mockMvc.perform(get("/orders")
                        .param("clientName", "Venus")
                        .param("applianceName", "Claw")
                        .cookie(mercury))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/orders/" + own.getId())))
                .andExpect(content().string(not(containsString("/orders/" + other.getId()))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    // ---------- Clients ----------

    @Test
    void clients_filterByCardAndBlockedStatus() throws Exception {
        Client venus = clientRepository.findByEmail("venus@gmail.com").orElseThrow();
        blockedClientRepository.saveAndFlush(new BlockedClient(venus.getId()));

        mockMvc.perform(get("/clients")
                        .param("blocked", "true")
                        .param("card", "2222")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Venus")))
                .andExpect(content().string(not(containsString("Mercury"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));

        mockMvc.perform(get("/clients")
                        .param("blocked", "false")
                        .param("email", "mercury@")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mercury")))
                .andExpect(content().string(not(containsString("Venus"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    // ---------- Employees ----------

    @Test
    void employees_filterByNameEmailAndDepartment() throws Exception {
        mockMvc.perform(get("/employees")
                        .param("department", "security")
                        .param("name", "deim")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Deimos")))
                .andExpect(content().string(not(containsString("Europa"))))
                .andExpect(content().string(not(containsString("Moon"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    // ---------- Manufacturers ----------

    @Test
    void manufacturers_filterByNameAndInUse() throws Exception {
        manufacturerRepository.saveAndFlush(new Manufacturer(null, "UnusedBrand"));

        mockMvc.perform(get("/manufacturers")
                        .param("inUse", "false")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UnusedBrand")))
                .andExpect(content().string(not(containsString("Samsung"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));

        mockMvc.perform(get("/manufacturers")
                        .param("inUse", "true")
                        .param("name", "sam")
                        .cookie(employee))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Samsung")))
                .andExpect(content().string(not(containsString("UnusedBrand"))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }

    @Test
    void appliances_negativeMinFiltersAreClampedToZero() throws Exception {
        mockMvc.perform(get("/appliances")
                        .param("minPower", "-10")
                        .param("minPrice", "-5.00")
                        .cookie(mercury))
                .andExpect(status().isOk())
                .andExpect(model().attribute("filter", hasProperty("minPower", is(0))))
                .andExpect(model().attribute("filter", hasProperty("minPrice", is(BigDecimal.ZERO))))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(7L))));
    }

    @Test
    void appliances_invertedMinAndMaxRangesAreSwappedAutomatically() throws Exception {
        mockMvc.perform(get("/appliances")
                        .param("minPower", "620")
                        .param("maxPower", "580")
                        .param("minPrice", "2.00")
                        .param("maxPrice", "1.00")
                        .cookie(mercury))
                .andExpect(status().isOk())
                .andExpect(model().attribute("filter", hasProperty("minPower", is(580))))
                .andExpect(model().attribute("filter", hasProperty("maxPower", is(620))))
                .andExpect(model().attribute("filter", hasProperty("minPrice", is(new BigDecimal("1.00")))))
                .andExpect(model().attribute("filter", hasProperty("maxPrice", is(new BigDecimal("2.00")))))
                .andExpect(content().string(containsString("Claw")))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(1L))));
    }
}