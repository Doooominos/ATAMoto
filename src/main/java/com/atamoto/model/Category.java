package com.atamoto.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "categories",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_category_name",
                        columnNames = "name"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nazwa kategorii jest wymagana")
    @Size(max = 100, message = "Nazwa może mieć maksymalnie 100 znaków")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Size(max = 500, message = "Opis może mieć maksymalnie 500 znaków")
    @Column(length = 500)
    private String description;
}
