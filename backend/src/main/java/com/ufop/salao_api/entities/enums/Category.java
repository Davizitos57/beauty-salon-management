package com.ufop.salao_api.entities.enums;

public enum Category {
    HAIR("Cabelo"),
    NAILS("Unhas"),
    AESTHETIC("Estética");

    private String name;

    Category(String name) {
        this.name = name;
    }

}
