package com.billing.software.controller;


import com.billing.software.dto.ProductDTO;
import com.billing.software.entity.Product;
import com.billing.software.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
@Slf4j
public class ProductController {



    private final ProductService productService;

    @PostMapping("/create/product")
    public ResponseEntity<ProductDTO> create(@RequestBody ProductDTO product) {
    	
    	log.info("REQUEST to add Product");
        ProductDTO productDTO=productService.createProduct(product);
        return new ResponseEntity<>(productDTO, HttpStatus.CREATED);
    }

    @PutMapping("/product/{id}")
    public ResponseEntity<ProductDTO> update(@PathVariable Long id, @RequestBody ProductDTO productDTO) {
        ProductDTO productDTO1=productService.updateProduct(id, productDTO);
        return new ResponseEntity<>(productDTO1, HttpStatus.OK);

    }

    @GetMapping("/all")
    public ResponseEntity<List<ProductDTO>> findAll(@RequestParam(defaultValue = "false") boolean onlyActive) {
        List<ProductDTO> productDTOS=productService.getAllProducts(onlyActive);
        return new ResponseEntity<>(productDTOS, HttpStatus.OK);
    }

    @GetMapping("/product/barcode/{barcode}")
    public ResponseEntity<ProductDTO> findByBarcode(@PathVariable String barcode) {
        ProductDTO productDTO=productService.getByBarcode(barcode);
        return new ResponseEntity<>(productDTO,HttpStatus.OK);

    }

//    @PatchMapping("/{id}/activate")
//    public ResponseEntity<Void> activate(@PathVariable Long id) {
//        productService.activate(id);
//        
//        log.info("Item activated");
//        return ResponseEntity.ok().build();
//    }
//    @PatchMapping("/{id}/deactivate")
//    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
//        productService.deactivate(id);
//        
//        log.info("Item Deactivetaed");
//        return ResponseEntity.ok().build();
//    }
    
    
    @PutMapping("/status/{id}")
//    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Product statusUpdate(@RequestParam Boolean status, @PathVariable Long id) {
    	
    	log.info("REQUEST to status update of id: {}", id);
    	return productService.setStatus(status, id);
    }

    @PostMapping("/{id}/stock/add/{qty}")
    public ResponseEntity<ProductDTO> addStock(
            @PathVariable Long id,
            @PathVariable Integer qty) {
        return ResponseEntity.ok(productService.addStock(id, qty));
    }
    
    
    @PostMapping("/{id}/stock/reduce/{qty}")
    public ResponseEntity<ProductDTO> reduceStock(
            @PathVariable Long id,
            @PathVariable Integer qty) {
        return ResponseEntity.ok(productService.reduceStock(id, qty));
    }

}
