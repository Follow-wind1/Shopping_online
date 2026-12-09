package com.snow.trade.product.repo;

import com.snow.trade.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndDeletedFalse(Long id);

    /** 管理台：按状态 / 标题关键字列出商品（status 传 null 表示全部）。 */
    @Query("select p from Product p where p.deleted = false "
            + "and (:status is null or p.status = :status) "
            + "and (:kw is null or lower(p.title) like lower(concat('%', :kw, '%'))) "
            + "order by p.id desc")
    List<Product> findForAdmin(@Param("status") Integer status, @Param("kw") String kw, Pageable pageable);

    List<Product> findBySellerIdAndDeletedFalseOrderByIdDesc(Long sellerId);

    List<Product> findByStatusAndDeletedFalseOrderByIdDesc(Integer status);

    @Query("select distinct p.category from Product p where p.deleted = false and p.category is not null order by p.category")
    List<String> findCategories();

    @Query("select count(p) from Product p where p.sellerId = :sellerId and p.deleted = false")
    long countBySeller(@Param("sellerId") Long sellerId);

    /** 企业商品原子扣库存：库存不足或已下架时影响行数为 0。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.stock = p.stock - :qty, p.updatedAt = :now "
            + "where p.id = :id and p.type = 1 and p.status = 1 and p.deleted = false and p.stock >= :qty")
    int deductStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") LocalDateTime now);

    /** 库存扣到 0 的企业商品标记为已售出。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.status = 4, p.updatedAt = :now "
            + "where p.id = :id and p.status = 1 and p.stock <= 0")
    int markSoldOut(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** 个人商品置为已售出（乐观锁：仅当仍在售时生效）。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.status = 4, p.updatedAt = :now where p.id = :id and p.status = 1")
    int markSoldOutAny(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** 撤销订单/支付失败时归还库存。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.stock = p.stock + :qty, p.updatedAt = :now where p.id = :id and p.type = 1")
    int addStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") LocalDateTime now);

    /** 把已售出状态恢复为上架。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.status = 1, p.updatedAt = :now where p.id = :id and p.status = 4")
    int restoreOnSale(@Param("id") Long id, @Param("now") LocalDateTime now);
}
