package com.ufop.salao_api.entities.enums;

public enum QuestionStatus {
    PENDING("PENDENTE"),
    ANSWERED("RESPONDIDO");

    private final String name;

    QuestionStatus(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
