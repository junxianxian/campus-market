package com.example.market;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private static final int MAX_PAGE_SIZE = 100;

    private  final  ProductMapper productMapper;

    public ProductServiceImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public List<Product> findAll() {
        return productMapper.findAll();
    }

    @Override
    public PageResult<Product> findPage(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        long total = productMapper.countAll();
        int offset = (safePage - 1) * safeSize;
        List<Product> items = productMapper.findPage(offset, safeSize);
        return new PageResult<>(items, total, safePage, safeSize);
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


