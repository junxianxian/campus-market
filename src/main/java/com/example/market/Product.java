package com.example.market;
import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class Product {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "描述不能为空")
    private String description;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal money;

    @NotBlank(message = "图片不能为空")
    private String photos;

    @NotNull(message = "分类不能为空")
    private Integer categoryId;

    private Integer status;

    private Integer sellerId;

    private Integer id;

    public String getDescription() {
        return description;
    }

    public Integer getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getMoney() {
        return money;
    }

    public String getPhotos() {
        return photos;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public Integer getStatus() {
        return status;
    }

    public Integer getSellerId() {
        return sellerId;
    }



    public void setTitle(String title) { this.title = title; }

    public void setId(Integer id) { this.id = id; }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setMoney(BigDecimal money) {
        this.money = money;
    }

    public void setPhotos(String photos) {
        this.photos = photos;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public void setSellerId(Integer sellerId) {
        this.sellerId = sellerId;
    }


}
