package com.ufop.salao_api.services.token;

import java.time.Instant;

/**
 * Token recém-gerado: o valor que vai na URL e o instante em que deixa de valer.
 */
public record AppointmentToken(String value, Instant expiresAt) {
}
