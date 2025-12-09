package com.billing.software.Invoice;
 
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
 
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
 
public class InvoiceHtmlBuilder {
 
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final int SCALE = 2;
 
    public static String build(Map<String, Object> requestData) throws IOException {
 
        InputStream inputStream = InvoiceHtmlBuilder.class
                .getClassLoader()
                .getResourceAsStream("templates/invoice.html");
 
        if (inputStream == null) {
            throw new IOException("invoice.html NOT FOUND in resources/templates/");
        }
 
        String template = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
 
        String customerName = (String) requestData.get("customerName");
        String phone = (String) requestData.get("phoneNumber");
        String invoiceId = (String) requestData.get("invoiceId");
        LocalDateTime billingDate = (LocalDateTime) requestData.get("billingDate");
 
        List<Map<String, Object>> items = objectMapper.convertValue(
                requestData.get("items"),
                new TypeReference<List<Map<String, Object>>>() {}
        );
 
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;
 
        StringBuilder rows = new StringBuilder();
 
        for (Map<String, Object> item : items) {
 
            String name = (String) item.get("name");
            int qty = ((Number) item.get("quantity")).intValue();
 
            BigDecimal unitPrice = toDecimal(item.get("unitPrice"));
            BigDecimal discount = toDecimal(item.get("discountAmount"));
            BigDecimal gstPercent = toDecimal(item.get("gstPercent"));
 
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
 
            BigDecimal priceAfterDiscount = itemTotal.subtract(discount);
 
            BigDecimal gstAmount = priceAfterDiscount
                    .multiply(gstPercent)
                    .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);
 
            BigDecimal lineTotal = priceAfterDiscount.add(gstAmount);
 
            subtotal = subtotal.add(itemTotal);
            totalDiscount = totalDiscount.add(discount);
            totalGst = totalGst.add(gstAmount);
            grandTotal = grandTotal.add(lineTotal);
 
            rows.append("<tr>")
                    .append("<td>").append(name).append("</td>")
                    .append("<td>").append(qty).append("</td>")
                    .append("<td>₹").append(format(unitPrice)).append("</td>")
                    .append("<td>₹").append(format(discount)).append("</td>")
                    .append("<td>₹").append(format(priceAfterDiscount)).append("</td>")
                    .append("<td>").append(format(gstPercent)).append("</td>")
                    .append("<td>₹").append(format(gstAmount)).append("</td>")
                    .append("<td>₹").append(format(lineTotal)).append("</td>")
                    .append("</tr>");
        }
 
        BigDecimal amountSaved = totalDiscount;
 
        String formattedDate = billingDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
 
        template = template
                .replace("{{customerName}}", customerName)
                .replace("{{phone}}", phone)
                .replace("{{invoiceId}}", invoiceId)
                .replace("{{billingDate}}", formattedDate)
                .replace("{{items}}", rows.toString())
                .replace("{{subtotal}}", "₹" + format(subtotal))
                .replace("{{totalDiscount}}", "₹" + format(totalDiscount))
                .replace("{{totalGst}}", "₹" + format(totalGst))
                .replace("{{grandTotal}}", "₹" + format(grandTotal))
                .replace("{{amountSaved}}", "₹" + format(amountSaved))
                // shop details
                .replace("{{shopName}}", "DMart")
                .replace("{{shopAddress}}", "123 DSL Virtual Mall, Uppal, Hyderabad - 500039")
                .replace("{{shopPhone}}", "+91 9876543210")
                .replace("{{shopGST}}", "29ABCDE1234F1Z5");
 
        requestData.put("subtotal", subtotal);
        requestData.put("totalDiscount", totalDiscount);
        requestData.put("totalGst", totalGst);
        requestData.put("grandTotal", grandTotal);
        requestData.put("amountSaved", amountSaved);
 
        return template;
    }
 
    private static BigDecimal toDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof Number) return new BigDecimal(val.toString());
        return new BigDecimal(val.toString());
    }
 
    private static String format(BigDecimal val) {
        return val.setScale(SCALE, RoundingMode.HALF_UP).toPlainString();
    }
}