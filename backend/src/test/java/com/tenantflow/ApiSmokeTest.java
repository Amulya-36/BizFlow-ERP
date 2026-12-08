package com.tenantflow;

import com.tenantflow.config.DemoData;
import com.tenantflow.entity.Customer;
import com.tenantflow.repository.CustomerRepository;
import com.tenantflow.repository.InvoiceRepository;
import com.tenantflow.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:smoke;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=validate", "app.demo=true", "app.ai-api-key="
})
class ApiSmokeTest {
    @LocalServerPort
    private int port;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Autowired private DemoData demoData;
    @Autowired private CustomerRepository customerRecords;
    @Autowired private InvoiceRepository invoiceRecords;
    @Autowired private UserRepository users;
    @Autowired private EntityManager entityManager;

    @Test
    @Transactional
    void refreshesLegacyDemoCustomersInPlaceAndOnlyOnce() {
        long tenantId = users.findByEmail("admin@demo.com").orElseThrow().getTenant().getId();
        var seeded = customerRecords.findAllByTenantIdOrderByName(tenantId);
        assertEquals(java.util.List.of("Anil Kumar", "Karthik Sharma", "Sneha Reddy"),
            seeded.stream().map(Customer::getName).toList());
        Customer anil = seeded.get(0);
        Customer sneha = seeded.get(2);
        long anilId = anil.getId();
        long snehaId = sneha.getId();
        anil.setName("Orion Retail");
        anil.setEmail("billing@orion.example");
        anil.setGstNumber("29ABCDE1234F1Z2");
        sneha.setName("Kavya Enterprises");
        sneha.setEmail("accounts@kavya.example");
        sneha.setGstNumber("29ABCDE1234F1Z3");
        customerRecords.delete(seeded.get(1));
        entityManager.flush();
        entityManager.clear();

        demoData.run(new DefaultApplicationArguments());
        demoData.run(new DefaultApplicationArguments());
        entityManager.flush();
        entityManager.clear();

        var refreshed = customerRecords.findAllByTenantIdOrderByName(tenantId);
        assertEquals(java.util.List.of("Anil Kumar", "Karthik Sharma", "Sneha Reddy"),
            refreshed.stream().map(Customer::getName).toList());
        assertEquals(anilId, refreshed.get(0).getId());
        assertEquals(snehaId, refreshed.get(2).getId());
        refreshed.forEach(customer -> {
            assertNull(customer.getGstNumber());
            assertTrue(customer.getBillingAddress().contains("Telangana"));
        });
        assertTrue(invoiceRecords.findAllByTenantIdOrderByIdDesc(tenantId).stream()
            .anyMatch(invoice -> invoice.getCustomer().getId() == anilId));
    }

    @Test
    void demoBillingAndTenantBoundariesWorkOverHttp() throws Exception {
        var admin = login("admin@demo.com", "Admin@123");
        var staff = login("staff@demo.com", "Staff@123");
        assertEquals(403, request("GET", "/staff", staff, "").statusCode());
        assertEquals(400, request("PATCH", "/staff/" + admin.path("userId").asLong() + "/toggle-status", admin, "").statusCode());

        var summary = request("GET", "/dashboard/summary", admin, "");
        assertEquals(200, summary.statusCode(), summary.body());
        assertEquals(6, json.readTree(summary.body()).path("monthlySeries").size());
        var invoices = json.readTree(request("GET", "/invoices", staff, "").body());
        long invoiceId = invoices.get(0).path("id").asLong();
        var pdf = request("GET", "/invoices/" + invoiceId + "/pdf", staff, "");
        assertEquals(200, pdf.statusCode());
        assertTrue(pdf.body().startsWith("%PDF"));

        var registration = request("POST", "/auth/register-tenant", null, """
            {"companyName":"Independent workspace","adminName":"Anita","email":"anita@example.com","password":"Example@123"}
            """);
        assertEquals(201, registration.statusCode(), registration.body());
        var foreign = json.readTree(registration.body());
        assertEquals("[]", request("GET", "/invoices", foreign, "").body());
        assertEquals(404, request("PATCH", "/invoices/" + invoiceId + "/pay", foreign, "").statusCode());
        assertEquals(404, request("GET", "/invoices/" + invoiceId + "/pdf", foreign, "").statusCode());

        var products = json.readTree(request("GET", "/products", staff, "").body());
        var customers = json.readTree(request("GET", "/customers", staff, "").body());
        long productId = products.get(0).path("id").asLong();
        long customerId = customers.get(0).path("id").asLong();
        String order = """
            {"customerId":%d,"items":[{"productId":%d,"quantity":1}]}
            """.formatted(customerId, productId);
        var created = request("POST", "/invoices", staff, order);
        assertEquals(201, created.statusCode(), created.body());
        var invoice = json.readTree(created.body());
        assertEquals("INV-0008", invoice.path("invoiceNumber").asText());
        assertEquals("PENDING", invoice.path("status").asText());
        assertEquals(invoice.path("cgstTotal"), invoice.path("sgstTotal"));
        var paid = request("PATCH", "/invoices/" + invoice.path("id").asLong() + "/pay", staff, "");
        assertEquals(200, paid.statusCode(), paid.body());
        assertEquals("PAID", json.readTree(paid.body()).path("status").asText());

        var scanned = scanReceipt(staff);
        assertEquals(201, scanned.statusCode(), scanned.body());
        var expense = json.readTree(scanned.body());
        assertTrue(expense.path("aiExtracted").asBoolean());
        assertEquals("Metro Logistics", expense.path("vendorName").asText());
        assertEquals(1180, expense.path("amount").asInt());
        assertEquals(180, expense.path("gstPaid").asInt());
        assertEquals("[]", request("GET", "/expenses", foreign, "").body());

        var staffUpdate = request("PATCH", "/staff/" + staff.path("userId").asLong() + "/toggle-status", admin, "");
        assertEquals(200, staffUpdate.statusCode(), staffUpdate.body());
        assertEquals(401, request("GET", "/dashboard/summary", staff, "").statusCode());
    }

    private HttpResponse<String> scanReceipt(JsonNode profile) throws Exception {
        var bytes = new java.io.ByteArrayOutputStream();
        var document = new com.lowagie.text.Document();
        com.lowagie.text.pdf.PdfWriter.getInstance(document, bytes);
        document.open();
        document.add(new com.lowagie.text.Paragraph("Metro Logistics\nDate: 07/12/2026\nCGST: 90.00\nSGST: 90.00\nGrand total: INR 1,180.00"));
        document.close();
        var prefix = "--TestReceipt\r\nContent-Disposition: form-data; name=\"file\"; filename=\"receipt.pdf\"\r\nContent-Type: application/pdf\r\n\r\n";
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/expenses/scan"))
            .timeout(Duration.ofSeconds(12))
            .header("Authorization", "Bearer " + profile.path("token").asText())
            .header("Content-Type", "multipart/form-data; boundary=TestReceipt")
            .POST(HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(prefix),
                HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray()),
                HttpRequest.BodyPublishers.ofString("\r\n--TestReceipt--\r\n")));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode login(String email, String password) throws Exception {
        var response = request("POST", "/auth/login", null, json.writeValueAsString(
            java.util.Map.of("email", email, "password", password)));
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private HttpResponse<String> request(String method, String path, JsonNode profile, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api" + path))
            .timeout(Duration.ofSeconds(12)).header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (profile != null) request.header("Authorization", "Bearer " + profile.path("token").asText());
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
