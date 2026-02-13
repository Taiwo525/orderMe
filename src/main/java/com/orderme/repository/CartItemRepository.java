package com.orderme.repository;

import com.orderme.model.Cart;
import com.orderme.model.CartItem;
import com.orderme.model.Food;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    CartItem findByCartAndFood(Cart cart, Food food);
}
