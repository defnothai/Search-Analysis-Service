package com.g8.productelasticsearch.config;

import com.g8.productelasticsearch.entities.Brand;
import com.g8.productelasticsearch.entities.Category;
import com.g8.productelasticsearch.entities.Product;
import com.g8.productelasticsearch.entities.Role;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.enums.UserRole;
import com.g8.productelasticsearch.repository.jpa.BrandJpaRepository;
import com.g8.productelasticsearch.repository.jpa.CategoryJpaRepository;
import com.g8.productelasticsearch.repository.jpa.ProductJpaRepository;
import com.g8.productelasticsearch.repository.jpa.RoleJpaRepository;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import com.g8.productelasticsearch.service.RoleService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
@Component
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@EnableJpaRepositories(basePackages = "com.g8.productelasticsearch.repository.jpa")
public class DataInit implements CommandLineRunner {

    RoleJpaRepository roleJpaRepository;
    UserJpaRepository userJpaRepository;
    BrandJpaRepository brandJpaRepository;
    CategoryJpaRepository categoryJpaRepository;
    ProductJpaRepository productJpaRepository;
    RoleService roleService;
    PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        //initRoles();
        //initUsers();
        //initBrandsAndCategories();
        // initProducts();
    }

    private void initRoles() {
        if (roleJpaRepository.findAll().isEmpty()) {
            Role adminRole = Role.builder().name(UserRole.ADMIN).build();
            Role userRole = Role.builder().name(UserRole.USER).build();
            roleJpaRepository.saveAll(List.of(adminRole, userRole));
        }
    }

    private void initUsers() {
        if (userJpaRepository.findAll().isEmpty()) {
            User user = User.builder()
                    .username("user")
                    .password(passwordEncoder.encode("123456"))
                    .build();
            user.setRoles(Set.of(roleService.findByName(UserRole.ADMIN)));
            userJpaRepository.save(user);
        }
    }

    private void initBrandsAndCategories() {
        if (brandJpaRepository.findAll().isEmpty()) {
            Brand samsung = Brand.builder().name("Samsung").country("Hàn Quốc").build();
            Brand apple = Brand.builder().name("Apple").country("Mỹ").build();
            Brand xiaomi = Brand.builder().name("Xiaomi").country("Trung Quốc").build();
            Brand dell = Brand.builder().name("Dell").country("Mỹ").build();
            brandJpaRepository.saveAll(List.of(samsung, apple, xiaomi, dell));
        }

        if (categoryJpaRepository.findAll().isEmpty()) {
            Category smartphone = Category.builder().name("Điện thoại thông minh").description("Thiết bị di động").build();
            Category laptop = Category.builder().name("Máy tính xách tay").description("Máy tính di động").build();
            Category tablet = Category.builder().name("Máy tính bảng").description("Thiết bị máy tính bảng").build();
            Category computer = Category.builder().name("Máy tính để bàn").description("Thiết bị máy tính để bàn").build();
            categoryJpaRepository.saveAll(List.of(smartphone, laptop, tablet, computer));
        }
    }

    private void initProducts() {
        if (productJpaRepository.findAll().isEmpty()) {
            Brand samsung = brandJpaRepository.findByName("Samsung").orElseThrow();
            Brand apple = brandJpaRepository.findByName("Apple").orElseThrow();
            Brand xiaomi = brandJpaRepository.findByName("Xiaomi").orElseThrow();
            Brand dell = brandJpaRepository.findByName("Dell").orElseThrow();

            Category smartphone = categoryJpaRepository.findByName("Điện thoại thông minh").orElseThrow();
            Category laptop = categoryJpaRepository.findByName("Máy tính xách tay").orElseThrow();
            Category tablet = categoryJpaRepository.findByName("Máy tính bảng").orElseThrow();

            Product p1 = Product.builder()
                    .name("Samsung Galaxy S23")
                    .description("Điện thoại cao cấp của Samsung")
                    .price(999.99)
                    .quantity(50)
                    .brand(samsung)
                    .category(smartphone)
                    .createdAt(LocalDateTime.now())
                    .build();

            Product p2 = Product.builder()
                    .name("Apple iPhone 15")
                    .description("Điện thoại mới nhất của Apple")
                    .price(1199.99)
                    .quantity(40)
                    .brand(apple)
                    .category(smartphone)
                    .createdAt(LocalDateTime.now())
                    .build();

            Product p3 = Product.builder()
                    .name("Xiaomi Redmi Note 12")
                    .description("Điện thoại Android giá rẻ")
                    .price(299.99)
                    .quantity(100)
                    .brand(xiaomi)
                    .category(smartphone)
                    .createdAt(LocalDateTime.now())
                    .build();

            Product p4 = Product.builder()
                    .name("Dell XPS 13")
                    .description("Máy tính xách tay hiệu suất cao")
                    .price(1399.99)
                    .quantity(30)
                    .brand(dell)
                    .category(laptop)
                    .createdAt(LocalDateTime.now())
                    .build();

            Product p5 = Product.builder()
                    .name("Apple MacBook Pro 16\"")
                    .description("Laptop chuyên nghiệp cho nhà sáng tạo")
                    .price(2499.99)
                    .quantity(15)
                    .brand(apple)
                    .category(laptop)
                    .createdAt(LocalDateTime.now())
                    .build();

            Product p6 = Product.builder()
                    .name("Apple iPad Pro")
                    .description("Máy tính bảng cao cấp từ Apple")
                    .price(1099.99)
                    .quantity(25)
                    .brand(apple)
                    .category(tablet)
                    .createdAt(LocalDateTime.now())
                    .build();

            productJpaRepository.saveAll(List.of(p1, p2, p3, p4, p5, p6));
        }
    }
}
