package com.example.demo.controller;

import com.example.demo.entity.Category;
import com.example.demo.entity.Product;
import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.ProductRepository;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api")
public class DataController {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private ProductRepository productRepository;

    @PostConstruct
    @Transactional
    public void initData() {
        if (roleRepository.count() == 0) {
            Role adminRole = new Role("ADMIN");
            Role userRole = new Role("USER");
            adminRole = roleRepository.save(adminRole);
            userRole = roleRepository.save(userRole);

            User user1 = new User("alice");
            user1.addRole(adminRole);
            user1.addRole(userRole);

            User user2 = new User("bob");
            user2.addRole(userRole);

            userRepository.save(user1);
            userRepository.save(user2);

            Category electronics = new Category("Electronics");
            Category books = new Category("Books");
            electronics = categoryRepository.save(electronics);
            books = categoryRepository.save(books);

            Product p1 = new Product("Laptop", 1200.0);
            p1.setCategory(electronics);
            Product p2 = new Product("Smartphone", 800.0);
            p2.setCategory(electronics);
            Product p3 = new Product("Headphones", 150.0);
            p3.setCategory(electronics);

            Product p4 = new Product("Novel", 20.0);
            p4.setCategory(books);
            Product p5 = new Product("Textbook", 80.0);
            p5.setCategory(books);

            productRepository.save(p1);
            productRepository.save(p2);
            productRepository.save(p3);
            productRepository.save(p4);
            productRepository.save(p5);
        }
    }

    // Endpoint to test JPQL custom query
    @GetMapping("/products/jpql")
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> getProductsByPriceJpql(
            @RequestParam(defaultValue = "0") Double minPrice,
            @RequestParam(defaultValue = "1000") Double maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "2") int size,
            @RequestParam(defaultValue = "price") String sortBy) {

        return productRepository.findProductsByPriceRangeJPQL(
                minPrice, maxPrice, PageRequest.of(page, size, Sort.by(sortBy).ascending()))
                .map(p -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", p.getId());
                    map.put("name", p.getName());
                    map.put("price", p.getPrice());
                    map.put("category", p.getCategory().getName());
                    return map;
                });
    }

    // Endpoint to test Criteria API
    @GetMapping("/products/criteria")
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> getProductsByPriceCriteria(
            @RequestParam(defaultValue = "0") Double minPrice,
            @RequestParam(defaultValue = "1000") Double maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "2") int size,
            @RequestParam(defaultValue = "price") String sortBy) {

        Specification<Product> priceSpec = (root, query, criteriaBuilder) ->
                criteriaBuilder.between(root.get("price"), minPrice, maxPrice);

        return productRepository.findAll(priceSpec, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, sortBy)))
                .map(p -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", p.getId());
                    map.put("name", p.getName());
                    map.put("price", p.getPrice());
                    map.put("category", p.getCategory().getName());
                    return map;
                });
    }

    // Endpoint to test Many-to-Many fetching
    @GetMapping("/users/by-role")
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> getUsersByRole(
            @RequestParam String roleName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<User> users = userRepository.findUsersByRoleName(roleName, PageRequest.of(page, size));
        return users.map(user -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", user.getId());
            map.put("username", user.getUsername());
            // Need to return role names rather than full objects to avoid lazy loading issues without DTOs
            map.put("roles", user.getRoles().stream().map(Role::getName).toList());
            return map;
        });
    }
}
