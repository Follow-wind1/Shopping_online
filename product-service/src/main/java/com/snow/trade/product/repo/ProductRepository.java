package com.snow.trade.product.repo;

import com.snow.trade.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndDeletedFalse(Long id);

    List<Product> findBySellerIdAndDeletedFalseOrderByIdDesc(Long sellerId);

    List<Product> findByStatusAndDeletedFalseOrderByIdDesc(Integer status);

    @Query("select distinct p.category from Product p where p.deleted = false and p.category is not null order by p.category")
    List<String> findCategories();

    @Query("select count(p) from Product p where p.sellerId = :sellerId and p.deleted = false")
    long countBySeller(@Param("sellerId") Long sellerId);
}
