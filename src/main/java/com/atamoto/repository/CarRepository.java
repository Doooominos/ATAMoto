package com.atamoto.repository;

import com.atamoto.model.Car;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CarRepository extends JpaRepository<Car, Long> {

    List<Car> findByBrandIgnoreCase(String brand);

    List<Car> findByModelContainingIgnoreCase(String model);

    List<Car> findByPriceLessThanEqual(double price);

    List<Car> findByAvailableTrue();

    boolean existsByCategory_Id(Long categoryId);
}
