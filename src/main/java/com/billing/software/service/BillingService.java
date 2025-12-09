package com.billing.software.service;

import com.billing.software.dto.*;
import com.billing.software.entity.Bill;
import com.billing.software.entity.BillItem;
import com.billing.software.entity.Product;
import com.billing.software.repository.BillItemRepository;
import com.billing.software.repository.BillRepository;
import com.billing.software.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class BillingService {

    private final ProductRepository productRepo;
    private final BillRepository billRepo;
    private final BillItemRepository billItemRepo;

    public BillingResponseDTO createBill(BillingRequestDTO request) {

        Map<String, Integer> mergedItems = new HashMap<>();
        for (BillingItemRequest item : request.getItems()) {
            mergedItems.merge(item.getBarcode(), item.getQuantity(), Integer::sum);
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;

        Bill bill = new Bill();
        bill.setBillNumber("BILL-" + System.currentTimeMillis());
        bill.setPaymentMethod(request.getPaymentMethod());
        bill.setBillTime(LocalDateTime.now());
        billRepo.save(bill);

        List<BillItemResponseDTO> responseItems = new ArrayList<>();

        for (var entry : mergedItems.entrySet()) {

            String barcode = entry.getKey();
            int quantity = entry.getValue();

            Product product = productRepo.findByBarcode(barcode)
                    .orElseThrow(() -> new RuntimeException("Product not found: " + barcode));

            if (product.getStockQty() < quantity)
                throw new RuntimeException("Not enough stock for product: " + product.getName());

            BigDecimal unitPrice = product.getPrice();
            BigDecimal discountPerUnit = BigDecimal.ZERO;

            if (product.getDiscountType() != null && product.getDiscountValue() != null) {
                switch (product.getDiscountType()) {
                    case PERCENTAGE:
                        discountPerUnit = unitPrice
                                .multiply(product.getDiscountValue())
                                .divide(BigDecimal.valueOf(100));
                        break;
                    case FLAT:
                        discountPerUnit = product.getDiscountValue();
                        break;
                    default:
                        discountPerUnit = BigDecimal.ZERO;
                }
            }

            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            BigDecimal discountTotal = discountPerUnit.multiply(BigDecimal.valueOf(quantity));
            BigDecimal discountedTotal = itemTotal.subtract(discountTotal);

            BigDecimal gstAmount = discountedTotal
                    .multiply(product.getGstPercent())
                    .divide(BigDecimal.valueOf(100));

            BigDecimal lineTotal = discountedTotal.add(gstAmount);

            subtotal = subtotal.add(itemTotal);
            totalDiscount = totalDiscount.add(discountTotal);
            totalGst = totalGst.add(gstAmount);

            product.setStockQty(product.getStockQty() - quantity);
            if (product.getStockQty() == 0) product.setActive(false);
            productRepo.save(product);

            BillItem billItem = new BillItem();
            billItem.setBill(bill);
            billItem.setProduct(product);
            billItem.setQuantity(quantity);
            billItem.setUnitPrice(unitPrice);
            billItem.setDiscountAmount(discountTotal);
            billItem.setPriceAfterDiscount(discountedTotal);
            billItem.setGstAmount(gstAmount);
            billItem.setLineTotal(lineTotal);
            billItemRepo.save(billItem);

            responseItems.add(
                    BillItemResponseDTO.builder()
                            .itemName(product.getName())
                            .hsnCode(product.getHsnCode())
                            .quantity(quantity)
                            .unitPrice(unitPrice)
                            .discountAmount(discountPerUnit)
                            .priceAfterDiscount(discountedTotal)
                            .gstPercent(product.getGstPercent())
                            .gstAmount(gstAmount)
                            .lineTotal(lineTotal)
                            .savedAmount(discountTotal)
                            .build()
            );
        }

        BigDecimal grandTotal = subtotal.subtract(totalDiscount).add(totalGst);

        return BillingResponseDTO.builder()
                .billNumber(bill.getBillNumber())
                .billTime(LocalDateTime.now())
                .paymentMethod(request.getPaymentMethod())
                .subtotalAmount(subtotal)
                .totalDiscount(totalDiscount)
                .totalGst(totalGst)
                .grandTotal(grandTotal)
                .items(responseItems)
                .build();
    }

    public BillItemResponseDTO scanSingleItem(String barcode) {

        Product product = productRepo.findByBarcode(barcode)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        BigDecimal unitPrice = product.getPrice();
        BigDecimal discountPerUnit = BigDecimal.ZERO;

        if (product.getDiscountType() != null && product.getDiscountValue() != null) {
            switch (product.getDiscountType()) {
                case PERCENTAGE:
                    discountPerUnit = unitPrice
                            .multiply(product.getDiscountValue())
                            .divide(BigDecimal.valueOf(100));
                    break;
                case FLAT:
                    discountPerUnit = product.getDiscountValue();
                    break;
                default:
                    discountPerUnit = BigDecimal.ZERO;
            }
        }

        BigDecimal netPrice = unitPrice.subtract(discountPerUnit);
        BigDecimal gstAmount = netPrice
                .multiply(product.getGstPercent())
                .divide(BigDecimal.valueOf(100));

        BigDecimal lineTotal = netPrice.add(gstAmount);

        return BillItemResponseDTO.builder()
                .itemName(product.getName())
                .hsnCode(product.getHsnCode())
                .quantity(1)
                .unitPrice(unitPrice)
                .discountAmount(discountPerUnit)
                .priceAfterDiscount(netPrice)
                .gstPercent(product.getGstPercent())
                .gstAmount(gstAmount)
                .lineTotal(lineTotal)
                .savedAmount(discountPerUnit)
                .build();
    }
}
 