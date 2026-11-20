package com.example.market;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private  final  ProductMapper productMapper;

    public ProductServiceImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public List<Product> findAll() {
        return productMapper.findAll();
    }

    @Override
    public Integer add(Product product) {
        product.setStatus(1);
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public Product findById(Integer id) {
        return productMapper.findById(id);
    }

    @Override
    public boolean update(Integer id, Product product, Integer sellerId) {
        product.setId(id);
        product.setSellerId(sellerId);
        return productMapper.update(product) > 0;
    }

    @Override
    public boolean delete(Integer id, Integer sellerId) {
        return productMapper.deleteByIdAndSeller(id, sellerId) > 0;
    }
}


