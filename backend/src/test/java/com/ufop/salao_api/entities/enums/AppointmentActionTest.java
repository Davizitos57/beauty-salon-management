package com.ufop.salao_api.entities.enums;

import org.junit.jupiter.api.Test;

import static com.ufop.salao_api.entities.enums.AppointmentAction.CANCEL;
import static com.ufop.salao_api.entities.enums.AppointmentAction.CONFIRM;
import static com.ufop.salao_api.entities.enums.AppointmentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class AppointmentActionTest {

    @Test
    void confirmarPermitidoAPartirDePendenteConfirmacao() {
        assertThat(CONFIRM.isAllowedFrom(PENDING_CONFIRMATION)).isTrue();
    }

    @Test
    void confirmarContinuaPermitidoAPartirDeAgendado() {
        assertThat(CONFIRM.isAllowedFrom(SCHEDULED)).isTrue();
    }

    @Test
    void cancelarPermitidoAPartirDePendenteConfirmacao() {
        assertThat(CANCEL.isAllowedFrom(PENDING_CONFIRMATION)).isTrue();
    }

    @Test
    void nenhumaAcaoAPartirDeCanceladoOuConcluido() {
        assertThat(CONFIRM.isAllowedFrom(DENIED)).isFalse();
        assertThat(CONFIRM.isAllowedFrom(CONCLUDED)).isFalse();
        assertThat(CANCEL.isAllowedFrom(DENIED)).isFalse();
        assertThat(CANCEL.isAllowedFrom(CONCLUDED)).isFalse();
    }
}
