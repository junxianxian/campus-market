package com.example.market;

import java.util.List;

public interface ProductService {

    List<Product> findAll();

    PageResult<Product> findPage(int page, int size);

    Integer add(Product product);

    Product findById(Integer id);

    boolean update(Integer id, Product product, Integer sellerId);

    boolean delete(Integer id, Integer sellerId);
}