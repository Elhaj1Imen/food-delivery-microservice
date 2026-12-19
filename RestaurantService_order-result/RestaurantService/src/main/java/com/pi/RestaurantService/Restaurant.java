package com.pi.RestaurantService;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "adresse")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le numéro est obligatoire")
    private String numero;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "La rue est obligatoire")
    private String rue;

    @NotBlank(message = "La cité est obligatoire")
    private String cite;

    @NotBlank(message = "La ville est obligatoire")
    private String ville;

    @Valid
    @OneToMany(mappedBy = "restaurant", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Menu> menus = new ArrayList<>();
}
