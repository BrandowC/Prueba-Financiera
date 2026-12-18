package com.pruebafinanciera.backend.service;

import com.pruebafinanciera.backend.dto.ConsignacionRequest;
import com.pruebafinanciera.backend.dto.RetiroRequest;
import com.pruebafinanciera.backend.dto.TransferenciaRequest;
import com.pruebafinanciera.backend.entity.Cuenta;
import com.pruebafinanciera.backend.entity.Movimiento;
import com.pruebafinanciera.backend.entity.Transaccion;
import com.pruebafinanciera.backend.enums.EstadoCuenta;
import com.pruebafinanciera.backend.enums.TipoCuenta;
import com.pruebafinanciera.backend.enums.TipoMovimiento;
import com.pruebafinanciera.backend.enums.TipoTransaccion;
import com.pruebafinanciera.backend.repository.CuentaRepository;
import com.pruebafinanciera.backend.repository.MovimientoRepository;
import com.pruebafinanciera.backend.repository.TransaccionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Pruebas unitarias de la logica del dinero. No usan base de datos.
@ExtendWith(MockitoExtension.class)
class TransaccionServiceTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private TransaccionRepository transaccionRepository;

    @Mock
    private MovimientoRepository movimientoRepository;

    @InjectMocks
    private TransaccionService transaccionService;

    private Cuenta cuenta(String numero, TipoCuenta tipo, String saldo) {
        Cuenta cuenta = new Cuenta();
        cuenta.setNumeroCuenta(numero);
        cuenta.setTipoCuenta(tipo);
        cuenta.setEstado(EstadoCuenta.ACTIVA);
        cuenta.setSaldo(new BigDecimal(saldo));
        cuenta.setSaldoDisponible(new BigDecimal(saldo));
        return cuenta;
    }

    private void existe(Cuenta cuenta) {
        when(cuentaRepository.findByNumeroCuenta(cuenta.getNumeroCuenta()))
                .thenReturn(Optional.of(cuenta));
    }

    private TransferenciaRequest transferencia(String origen, String destino, String monto) {
        TransferenciaRequest request = new TransferenciaRequest();
        request.setCuentaOrigen(origen);
        request.setCuentaDestino(destino);
        request.setMonto(new BigDecimal(monto));
        return request;
    }

    private RetiroRequest retiro(String numero, String monto) {
        RetiroRequest request = new RetiroRequest();
        request.setNumeroCuenta(numero);
        request.setMonto(new BigDecimal(monto));
        return request;
    }

    @Test
    void debeConsignarYSumarElSaldo() {
        Cuenta cuenta = cuenta("5300000001", TipoCuenta.AHORROS, "100");
        existe(cuenta);
        when(transaccionRepository.save(any(Transaccion.class)))
                .thenAnswer(llamada -> llamada.getArgument(0));

        ConsignacionRequest request = new ConsignacionRequest();
        request.setNumeroCuenta("5300000001");
        request.setMonto(new BigDecimal("50"));

        Transaccion resultado = transaccionService.consignar(request);

        assertEquals(TipoTransaccion.CONSIGNACION, resultado.getTipo());
        assertEquals(new BigDecimal("150"), cuenta.getSaldo());
        verify(movimientoRepository).save(any(Movimiento.class));
    }

    @Test
    void debeTransferirDeUnClienteAOtro() {
        Cuenta origen = cuenta("5300000001", TipoCuenta.AHORROS, "1000");
        Cuenta destino = cuenta("5300000002", TipoCuenta.AHORROS, "200");
        existe(origen);
        existe(destino);
        when(transaccionRepository.save(any(Transaccion.class)))
                .thenAnswer(llamada -> llamada.getArgument(0));

        transaccionService.transferir(transferencia("5300000001", "5300000002", "300"));

        assertEquals(new BigDecimal("700"), origen.getSaldo());
        assertEquals(new BigDecimal("500"), destino.getSaldo());

        // Debe quedar un DEBITO en el origen y un CREDITO en el destino
        ArgumentCaptor<Movimiento> movimientos = ArgumentCaptor.forClass(Movimiento.class);
        verify(movimientoRepository, times(2)).save(movimientos.capture());
        assertEquals(TipoMovimiento.DEBITO, movimientos.getAllValues().get(0).getTipo());
        assertEquals(TipoMovimiento.CREDITO, movimientos.getAllValues().get(1).getTipo());
    }

    @Test
    void noDebeTransferirSinSaldoSuficiente() {
        Cuenta origen = cuenta("5300000001", TipoCuenta.AHORROS, "100");
        Cuenta destino = cuenta("5300000002", TipoCuenta.AHORROS, "0");
        existe(origen);
        existe(destino);

        assertThrows(IllegalStateException.class, () -> transaccionService
                .transferir(transferencia("5300000001", "5300000002", "101")));

        assertEquals(new BigDecimal("100"), origen.getSaldo());
        verify(transaccionRepository, never()).save(any());
    }

    @Test
    void noDebeTransferirALaMismaCuenta() {
        assertThrows(IllegalArgumentException.class, () -> transaccionService
                .transferir(transferencia("5300000001", "5300000001", "10")));

        verify(cuentaRepository, never()).save(any());
    }

    // Prueba PARAMETRIZADA: el mismo test corre una vez por cada valor
    @ParameterizedTest
    @EnumSource(value = EstadoCuenta.class, names = {"INACTIVA", "CANCELADA"})
    void noDebeRetirarDeUnaCuentaNoActiva(EstadoCuenta estado) {
        Cuenta cuenta = cuenta("5300000001", TipoCuenta.AHORROS, "1000");
        cuenta.setEstado(estado);
        existe(cuenta);

        assertThrows(IllegalStateException.class,
                () -> transaccionService.retirar(retiro("5300000001", "10")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.01", "500", "1000000"})
    void ahorrosNoPuedeQuedarEnNegativo(String monto) {
        existe(cuenta("5300000001", TipoCuenta.AHORROS, "100"));

        assertThrows(IllegalStateException.class,
                () -> transaccionService.retirar(retiro("5300000001", monto)));
    }

    @Test
    void debeFallarSiLaCuentaNoExiste() {
        when(cuentaRepository.findByNumeroCuenta("999")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> transaccionService.retirar(retiro("999", "10")));
    }
}
