package com.orderme.service;

import com.orderme.dto.AddCartItemRequest;
import com.orderme.exception.ResourceNotFoundException;
import com.orderme.model.Cart;
import com.orderme.model.CartItem;
import com.orderme.model.Food;
import com.orderme.model.User;
import com.orderme.repository.CartItemRepository;
import com.orderme.repository.CartRepository;
import com.orderme.repository.FoodRepository;
import com.orderme.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final FoodRepository foodRepository;

    @Transactional
    public CartItem addItemToCart(AddCartItemRequest request, Long userId) {
        log.info("Adding item to cart for user: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        Food food = foodRepository.findById(request.getFoodId())
                .orElseThrow(() -> new ResourceNotFoundException("Food", request.getFoodId().toString()));

        Cart cart = user.getCart();
        if (cart == null) {
            cart = new Cart();
            cart.setCustomer(user);
            cart = cartRepository.save(cart);
            user.setCart(cart);
        }

        CartItem existingItem = cartItemRepository.findByCartAndFood(cart, food);
        
        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + request.getQuantity());
            existingItem.setTotalPrice(existingItem.getQuantity() * food.getPrice());
            return cartItemRepository.save(existingItem);
        }

        CartItem cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setFood(food);
        cartItem.setQuantity(request.getQuantity());
        cartItem.setTotalPrice(request.getQuantity() * food.getPrice());

        CartItem savedItem = cartItemRepository.save(cartItem);
        cart.getItems().add(savedItem);
        updateCartTotal(cart);

        return savedItem;
    }

    @Transactional
    public CartItem updateCartItemQuantity(Long cartItemId, int quantity) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", cartItemId.toString()));

        if (quantity <= 0) {
            cartItemRepository.delete(cartItem);
            updateCartTotal(cartItem.getCart());
            return null;
        }

        cartItem.setQuantity(quantity);
        cartItem.setTotalPrice(quantity * cartItem.getFood().getPrice());
        
        CartItem updated = cartItemRepository.save(cartItem);
        updateCartTotal(cartItem.getCart());
        
        return updated;
    }

    @Transactional
    public void removeItemFromCart(Long cartItemId, Long userId) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", cartItemId.toString()));

        Cart cart = cartItem.getCart();
        cart.getItems().remove(cartItem);
        cartItemRepository.delete(cartItem);
        updateCartTotal(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getCartByUserId(userId);
        cartItemRepository.deleteAll(cart.getItems());
        cart.getItems().clear();
        cart.setTotal(0);
        cartRepository.save(cart);
    }

    @Transactional(readOnly = true)
    public Cart getCartByUserId(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        Cart cart = user.getCart();
        if (cart == null) {
            cart = new Cart();
            cart.setCustomer(user);
            cart = cartRepository.save(cart);
        }
        return cart;
    }

    private void updateCartTotal(Cart cart) {
        int total = cart.getItems().stream()
                .mapToInt(item -> (int) item.getTotalPrice())
                .sum();
        cart.setTotal(total);
        cartRepository.save(cart);
    }
}
