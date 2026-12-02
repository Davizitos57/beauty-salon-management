package com.ufop.salao_api.dtos;

import java.util.UUID;

public record EmailRecordDTO(UUID id, String emailTo, String subjecy, String text) {
}
