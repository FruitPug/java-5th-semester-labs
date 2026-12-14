package com.example.lab1.infrastructure.repository;

import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.MostPurchasedProduct;
import com.example.lab1.domain.model.OrderStatus;
import com.example.lab1.domain.repository.CustomerOrderRepository;
import com.example.lab1.infrastructure.mapper.CustomerOrderInfrastructureMapper;
import com.example.lab1.infrastructure.persistence.entity.CustomerOrderEntity;
import com.example.lab1.infrastructure.persistence.entity.OrderItemEntity;
import com.example.lab1.infrastructure.persistence.entity.ProductEntity;
import com.example.lab1.infrastructure.persistence.repository.JpaCustomerOrderRepository;
import com.example.lab1.infrastructure.persistence.repository.JpaProductRepository;
import com.example.lab1.domain.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CustomerOrderRepositoryImpl implements CustomerOrderRepository {

    private final JpaCustomerOrderRepository jpaCustomerOrderRepository;
    private final JpaProductRepository jpaProductRepository;
    private final CustomerOrderInfrastructureMapper customerOrderMapper;

    @Override
    public CustomerOrder save(CustomerOrder order) {
        CustomerOrderEntity entity = customerOrderMapper.toEntity(order);
        List<Long> productIds = order.getItems().stream()
                .map(item -> item.getProduct().getId())
                .distinct()
                .toList();
        Map<Long, ProductEntity> productsById = new HashMap<>();

        for (ProductEntity product : jpaProductRepository.findAllById(productIds)) {
            productsById.put(product.getId(), product);
        }

        for (Long productId : productIds) {
            if (!productsById.containsKey(productId)) {
                throw new ProductNotFoundException(productId);
            }
        }

        for (OrderItemEntity item : entity.getItems()) {
            ProductEntity product = productsById.get(item.getProduct().getId());
            if (product == null) {
                throw new ProductNotFoundException(item.getProduct().getId());
            }
            item.setProduct(product);
            item.setOrder(entity);
        }

        return customerOrderMapper.toDomain(
                jpaCustomerOrderRepository.save(entity)
        );
    }

    @Override
    public Optional<CustomerOrder> findById(Long id) {
        return jpaCustomerOrderRepository.findById(id)
                .map(customerOrderMapper::toDomain);
    }

    @Override
    public Optional<CustomerOrder> findByOrderNumber(String orderNumber) {
        return jpaCustomerOrderRepository.findByOrderNumber(orderNumber)
                .map(customerOrderMapper::toDomain);
    }

    @Override
    public List<MostPurchasedProduct> findMostPurchasedProducts() {
        return jpaCustomerOrderRepository.findMostPurchasedProducts(
                List.of(OrderStatus.PAID, OrderStatus.SHIPPED)
        );
    }
}