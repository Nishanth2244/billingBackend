package com.billing.software.controller;
 
 
import com.billing.software.entity.BillingRequest;
import com.billing.software.Invoice.InvoiceHtmlBuilder;
import com.billing.software.repository.BillingRequestRepository;
import com.billing.software.service.FileStorageService;
import com.billing.software.service.PdfGeneratorService;
import com.billing.software.service.WhatsAppService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
 
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
 
@RestController
@CrossOrigin("*")
@RequestMapping("/api/billing")
@Slf4j
public class BillController {
 
    @Value("${app.public-base-url:}")
    private String publicBaseUrl;
 
    @Autowired
    private BillingRequestRepository billingRequestRepository;
 
    @Autowired
    private PdfGeneratorService pdfGeneratorService;
 
    @Autowired
    private FileStorageService fileStorageService;
 
    @Autowired
    private WhatsAppService whatsAppService;
 
    private final ObjectMapper objectMapper = new ObjectMapper();
 
    @PostMapping("/generate")
    public Map<String, Object> generateInvoice(@RequestBody Map<String, Object> requestData) {
 
        Map<String, Object> response = new HashMap<>();
 
        try {
            String customerName = (String) requestData.get("customerName");
            String phoneNumber = (String) requestData.get("phoneNumber");
            Object itemsObj = requestData.get("items");
 
            String invoiceId = "INV" + System.currentTimeMillis();
 
            // Create DB entity
            BillingRequest invoice = new BillingRequest();
            invoice.setInvoiceId(invoiceId);
            invoice.setCustomerName(customerName);
            invoice.setPhoneNumber(phoneNumber);
            invoice.setBillingDate(LocalDateTime.now());
            invoice.setItemsJson(objectMapper.writeValueAsString(itemsObj));
 
            // Prepare for HTML builder
            Map<String, Object> htmlData = new HashMap<>();
            htmlData.put("customerName", customerName);
            htmlData.put("phoneNumber", phoneNumber);
            htmlData.put("invoiceId", invoiceId);
            htmlData.put("items", itemsObj);
            htmlData.put("billingDate", invoice.getBillingDate());
 
            // Build HTML + totals
            String html = InvoiceHtmlBuilder.build(htmlData);
 
            // Assign totals to entity
            invoice.setSubtotal((BigDecimal) htmlData.get("subtotal"));
            invoice.setTotalDiscount((BigDecimal) htmlData.get("totalDiscount"));
            invoice.setTotalGst((BigDecimal) htmlData.get("totalGst"));
            invoice.setGrandTotal((BigDecimal) htmlData.get("grandTotal"));
            invoice.setAmountSaved((BigDecimal) htmlData.get("amountSaved"));
 
            // Save to DB
            invoice = billingRequestRepository.save(invoice);
 
            // Generate PDF
            byte[] pdf = pdfGeneratorService.generatePdfFromHtml(html);
            String fileName = "invoice_" + invoiceId + ".pdf";
            fileStorageService.saveInvoice(pdf, fileName);
 
            String publicUrl = "http://localhost:8080/api/billing/" + fileName;
 
            // Send WhatsApp link
            whatsAppService.sendInvoiceLink(phoneNumber, publicUrl, invoiceId, customerName);
 
            response.put("status", "success");
            response.put("message", "Invoice generated");
            response.put("invoiceId", invoiceId);
            response.put("billingId", invoice.getBillingId());
            response.put("downloadLink", publicUrl);
 
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
        }
 
        return response;
    }
 
 
    @GetMapping("/debug-template")
    public Map<String, Object> debugTemplate() {
        Map<String, Object> response = new HashMap<>();
 
        try {
            InputStream inputStream = InvoiceHtmlBuilder.class
                    .getClassLoader()
                    .getResourceAsStream("templates/invoice.html");
 
            if (inputStream == null) {
                response.put("status", "error");
                response.put("message", "Template file not found");
                return response;
            }
 
            byte[] bytes = inputStream.readAllBytes();
            String template = new String(bytes, StandardCharsets.UTF_8);
 
            // Analyze first 10 characters
            StringBuilder analysis = new StringBuilder();
            for (int i = 0; i < Math.min(10, template.length()); i++) {
                char c = template.charAt(i);
                analysis.append("Position ").append(i).append(": '");
 
                if (c == '\n') analysis.append("\\n");
                else if (c == '\r') analysis.append("\\r");
                else if (c == '\t') analysis.append("\\t");
                else if (c == ' ') analysis.append("[space]");
                else if (c == '\uFEFF') analysis.append("[BOM]");
                else if (c == '\u0000') analysis.append("[NULL]");
                else analysis.append(c);
 
                analysis.append("' (Unicode: ").append((int)c).append(")\n");
            }
 
            response.put("status", "success");
            response.put("template_length", template.length());
            response.put("first_200_chars", template.substring(0, Math.min(200, template.length())));
            response.put("character_analysis", analysis.toString());
            response.put("has_bom", template.startsWith("\uFEFF"));
            response.put("starts_with_doctype", template.trim().startsWith("<!DOCTYPE"));
 
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
        }
 
        return response;
    }
 
    @GetMapping("/{fileName}")
    public ResponseEntity<byte[]> getInvoiceFile(@PathVariable String fileName) {
        try {
            Path filePath = Paths.get("invoices").resolve(fileName);
 
            if (!Files.exists(filePath)) {
                log.warn("File not found: {}", filePath);
                return ResponseEntity.notFound().build();
            }
 
            byte[] fileContent = Files.readAllBytes(filePath);
 
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.set("Content-Disposition", "inline; filename=\"" + fileName + "\"");
            headers.set("Access-Control-Allow-Origin", "*");
            headers.set("Cache-Control", "no-cache, no-store, must-revalidate");
 
            return new ResponseEntity<>(fileContent, headers, HttpStatus.OK);
 
        } catch (Exception e) {
            log.error("Error serving file {}: {}", fileName, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}