package com.billing.software.service;
 
import com.billing.software.dto.ProductDTO;

import com.billing.software.entity.DiscountType;

import com.billing.software.entity.Product;

import com.billing.software.repository.CategoryRepository;

import com.billing.software.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
 
import java.math.BigDecimal;

import java.util.List;

import java.util.stream.Collectors;
 
@Service

@Transactional

@RequiredArgsConstructor

@Slf4j

public class ProductService {
 
    private final ProductRepository productRepository;

    private final CategoryRepository categoryRepository;
 
    private ProductDTO toDTO(Product p) {

        ProductDTO dto = new ProductDTO();
 
        dto.setId(p.getId());

        dto.setName(p.getName());

        dto.setBarcode(p.getBarcode());

        dto.setPrice(p.getPrice());

        dto.setDiscountType(p.getDiscountType());

        dto.setDiscountValue(p.getDiscountValue());

        dto.setActive(p.getActive());

        dto.setStockQty(p.getStockQty());

        dto.setGstPercent(p.getGstPercent());

        dto.setHsnCode(p.getHsnCode());
 
        if (p.getCategory() != null) {

            dto.setCategoryId(p.getCategory().getId());

        }
 
        return dto;

    }
 
    public ProductDTO createProduct(ProductDTO dto) {
 
        if (productRepository.existsByBarcode(dto.getBarcode()))

            throw new RuntimeException("Barcode already used: " + dto.getBarcode());
 
        Product p = new Product();

        p.setName(dto.getName());

        p.setBarcode(dto.getBarcode());

        p.setPrice(dto.getPrice());

        p.setDiscountType(dto.getDiscountType() != null ? dto.getDiscountType() : DiscountType.NONE);

        p.setDiscountValue(dto.getDiscountValue() != null ? dto.getDiscountValue() : BigDecimal.ZERO);

        p.setActive(dto.getActive() != null ? dto.getActive() : true);

        p.setStockQty(dto.getStockQty() != null ? dto.getStockQty() : 0);
 
        if (dto.getCategoryId() != null) {

            var cat = categoryRepository.findById(dto.getCategoryId())

                    .orElseThrow(() -> new RuntimeException("Category not found"));
 
            p.setCategory(cat);

            p.setHsnCode(cat.getDefaultHsn());

            p.setGstPercent(cat.getDefaultGst());

        }
 
        Product saved = productRepository.save(p);

        return toDTO(saved);

    }
 
    public ProductDTO updateProduct(Long id, ProductDTO dto) {
 
        Product p = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found"));
 
        if (dto.getName() != null) p.setName(dto.getName());

        if (dto.getBarcode() != null) p.setBarcode(dto.getBarcode());

        if (dto.getPrice() != null) p.setPrice(dto.getPrice());

        if (dto.getActive() != null) p.setActive(dto.getActive());

        if (dto.getStockQty() != null) p.setStockQty(dto.getStockQty());
 
        
        
        

        if (dto.getDiscountType() != null) {
 
            DiscountType oldType = p.getDiscountType();

            DiscountType newType = dto.getDiscountType();
 
            p.setDiscountType(newType);
 
            if (newType == DiscountType.NONE) {

                p.setDiscountValue(BigDecimal.ZERO);

            } else {

                if (dto.getDiscountValue() != null) {

                    p.setDiscountValue(dto.getDiscountValue());

                } else if (oldType != newType) {

                    p.setDiscountValue(BigDecimal.ZERO);

                }

            }

        }
 
        if (dto.getDiscountValue() != null && dto.getDiscountType() == null) {

            if (p.getDiscountType() == DiscountType.PERCENTAGE ||

                p.getDiscountType() == DiscountType.FLAT) {
 
                p.setDiscountValue(dto.getDiscountValue());

            }

        }

 
        if (dto.getCategoryId() != null) {

            var cat = categoryRepository.findById(dto.getCategoryId())

                    .orElseThrow(() -> new RuntimeException("Category not found"));
 
            p.setCategory(cat);

            p.setHsnCode(cat.getDefaultHsn());

            p.setGstPercent(cat.getDefaultGst());

        }
 
        return toDTO(p);

    }
 
    public ProductDTO addStock(Long id, Integer qty) {
 
        Product p = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found"));
 
        p.setStockQty(p.getStockQty() + qty);
 
        if (p.getStockQty() > 0)

            p.setActive(true);
 
        return toDTO(p);

    }
 
    public ProductDTO reduceStock(Long id, Integer qty) {
 
        Product p = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found"));
 
        if (p.getStockQty() < qty)

            throw new RuntimeException("Insufficient stock");
 
        p.setStockQty(p.getStockQty() - qty);
 
        if (p.getStockQty() == 0)

            p.setActive(false);
 
        return toDTO(p);

    }
 
    public void activate(Long id) {

        Product p = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found"));

        p.setActive(true);

    }
 
    public void deactivate(Long id) {

        Product p = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found"));

        p.setActive(false);

    }
 
    public List<ProductDTO> getAllProducts(boolean onlyActive) {

        return productRepository.findAll().stream()

                .filter(p -> !onlyActive || Boolean.TRUE.equals(p.getActive()))

                .map(this::toDTO)

                .collect(Collectors.toList());

    }
 
    public ProductDTO getByBarcode(String barcode) {

        Product p = productRepository.findByBarcode(barcode)

                .orElseThrow(() -> new RuntimeException("Product not found with barcode: " + barcode));

        return toDTO(p);

    }
 
    public Product setStatus(Boolean status, Long id) {
 
        Product product = productRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("Product not found with Id "+ id));
 
        product.setActive(status);

        log.info("{} product status set to {} succesfully", product.getName(), status);

        return productRepository.save(product);

    }

}

 