package com.ufop.salao_api.entities.enums;

public enum Category {
    HAIR("Cabelo"),
    NAILS("Unhas"),
    AESTHETIC("Estética"),
    EYEBROW("Sobrancelhas");

    private String name;

    Category(String name) {
        this.name = name;
    }

}
