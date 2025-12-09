package com.billing.software.controller;

import com.billing.software.dto.CategoryDTO;
import com.billing.software.entity.Category;
import com.billing.software.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
@Slf4j
public class CategoryController {

    private final CategoryService categoryService;

    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @PostMapping("/category/create")
    public ResponseEntity<CategoryDTO> create(@RequestBody CategoryDTO dto) {
        
        log.info("REQUEST to add CATEGORY");
        return ResponseEntity.ok(categoryService.createCategory(dto));
    }

    @GetMapping("/category/all")
    public ResponseEntity<List<CategoryDTO>> all(
            @RequestParam(defaultValue = "false") boolean onlyActive) {
        return ResponseEntity.ok(categoryService.getAllCategories(onlyActive));
    }

    @PutMapping("/category/{id}")
    public ResponseEntity<CategoryDTO> update(
            @PathVariable Long id,
            @RequestBody CategoryDTO dto) {
        return ResponseEntity.ok(categoryService.updateCategory(id, dto));
    }
    @PostMapping("/category/bulk-insert")
    public ResponseEntity<?> bulkInsertCategories(@RequestBody List<CategoryDTO> categories) {
        return ResponseEntity.ok(categoryService.bulkInsert(categories));
    }
}
