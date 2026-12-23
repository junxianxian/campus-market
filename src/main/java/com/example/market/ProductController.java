package com.example.market;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;


@RestController
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products")
    public PageResult<Product> products(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return productService.findPage(page, size);
    }

    @PostMapping("/products")
    public Integer add(@Valid @RequestBody Product product, HttpServletRequest request) {
        Integer sellerId = (Integer) request.getAttribute("userId");
        product.setSellerId(sellerId);
        return productService.add(product);
    }

    @GetMapping("/products/{id}")
    public Product detail(@PathVariable Integer id) {
        Product product = productService.findById(id);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    @PutMapping("/products/{id}")
    public void update(@PathVariable Integer id, @Valid @RequestBody Product product,
                       HttpServletRequest request) {
        Integer sellerId = (Integer) request.getAttribute("userId");
        if (!productService.update(id, product, sellerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在");
        }
    }

    @DeleteMapping("/products/{id}")
    public void delete(@PathVariable Integer id, HttpServletRequest request) {
        Integer sellerId = (Integer) request.getAttribute("userId");
        if (!productService.delete(id, sellerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在");
        }
    }
}