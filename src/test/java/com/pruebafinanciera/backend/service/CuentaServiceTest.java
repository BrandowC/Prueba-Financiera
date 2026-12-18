package com.pruebafinanciera.backend.service;

import com.pruebafinanciera.backend.dto.CrearCuentaRequest;
import com.pruebafinanciera.backend.entity.Cliente;
import com.pruebafinanciera.backend.entity.Cuenta;
import com.pruebafinanciera.backend.enums.EstadoCuenta;
import com.pruebafinanciera.backend.enums.TipoCuenta;
import com.pruebafinanciera.backend.repository.ClienteRepository;
import com.pruebafinanciera.backend.repository.CuentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @InjectMocks
    private CuentaService cuentaService;

    // Parametrizada: ahorros empieza por 53 y corriente por 33
    @ParameterizedTest
    @CsvSource({"AHORROS, 53", "CORRIENTE, 33"})
    void debeCrearCuentaActivaConSaldoCeroYPrefijo(TipoCuenta tipo, String prefijo) {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(new Cliente()));
        when(cuentaRepository.save(any(Cuenta.class)))
                .thenAnswer(llamada -> llamada.getArgument(0));

        CrearCuentaRequest request = new CrearCuentaRequest();
        request.setClienteId(1L);
        request.setTipoCuenta(tipo);

        Cuenta cuenta = cuentaService.crearCuenta(request);

        assertEquals(10, cuenta.getNumeroCuenta().length());
        assertTrue(cuenta.getNumeroCuenta().startsWith(prefijo));
        assertEquals(EstadoCuenta.ACTIVA, cuenta.getEstado());
        assertEquals(BigDecimal.ZERO, cuenta.getSaldo());
    }

    @Test
    void noDebeCrearCuentaSiElClienteNoExiste() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        CrearCuentaRequest request = new CrearCuentaRequest();
        request.setClienteId(99L);
        request.setTipoCuenta(TipoCuenta.AHORROS);

        assertThrows(RuntimeException.class, () -> cuentaService.crearCuenta(request));
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void noDebeCancelarUnaCuentaConSaldo() {
        Cuenta cuenta = new Cuenta();
        cuenta.setSaldo(new BigDecimal("10"));
        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(cuenta));

        assertThrows(IllegalStateException.class, () -> cuentaService.cancelarCuenta(1L));
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    void debeCancelarUnaCuentaEnCero() {
        Cuenta cuenta = new Cuenta();
        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.save(cuenta)).thenReturn(cuenta);

        assertEquals(EstadoCuenta.CANCELADA, cuentaService.cancelarCuenta(1L).getEstado());
    }
}
