package com.pruebafinanciera.backend;

import com.pruebafinanciera.backend.dto.ConsignacionRequest;
import com.pruebafinanciera.backend.dto.CrearCuentaRequest;
import com.pruebafinanciera.backend.dto.TransferenciaRequest;
import com.pruebafinanciera.backend.entity.Cliente;
import com.pruebafinanciera.backend.entity.Cuenta;
import com.pruebafinanciera.backend.entity.Movimiento;
import com.pruebafinanciera.backend.enums.TipoCuenta;
import com.pruebafinanciera.backend.repository.MovimientoRepository;
import com.pruebafinanciera.backend.service.ClienteService;
import com.pruebafinanciera.backend.service.CuentaService;
import com.pruebafinanciera.backend.service.TransaccionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

// Prueba de INTEGRACION: toda la app contra un PostgreSQL real y desechable.
// No toca la base de desarrollo. Necesita Docker abierto.
@SpringBootTest
@Testcontainers
class TransferenciaIntegracionTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private CuentaService cuentaService;

    @Autowired
    private TransaccionService transaccionService;

    @MockitoSpyBean
    private MovimientoRepository movimientoRepository;

    private Cuenta cuentaDeNuevoCliente(String documento) {
        Cliente cliente = new Cliente();
        cliente.setTipoIdentificacion("CC");
        cliente.setNumeroIdentificacion(documento);
        cliente.setNombres("Cliente");
        cliente.setApellido("Prueba");
        cliente.setCorreoElectronico("cliente" + documento + "@example.com");
        cliente.setFechaNacimiento(LocalDate.now().minusYears(30));

        CrearCuentaRequest request = new CrearCuentaRequest();
        request.setClienteId(clienteService.crearCliente(cliente).getId());
        request.setTipoCuenta(TipoCuenta.AHORROS);
        return cuentaService.crearCuenta(request);
    }

    private void consignar(Cuenta cuenta, String monto) {
        ConsignacionRequest request = new ConsignacionRequest();
        request.setNumeroCuenta(cuenta.getNumeroCuenta());
        request.setMonto(new BigDecimal(monto));
        transaccionService.consignar(request);
    }

    private TransferenciaRequest transferencia(Cuenta origen, Cuenta destino, String monto) {
        TransferenciaRequest request = new TransferenciaRequest();
        request.setCuentaOrigen(origen.getNumeroCuenta());
        request.setCuentaDestino(destino.getNumeroCuenta());
        request.setMonto(new BigDecimal(monto));
        return request;
    }

    private BigDecimal saldo(Cuenta cuenta) {
        return cuentaService.buscarCuentaPorId(cuenta.getId()).getSaldo();
    }

    @Test
    void transfiereEntreDosClientesYGuardaEnLaBase() {
        Cuenta origen = cuentaDeNuevoCliente("1001");
        Cuenta destino = cuentaDeNuevoCliente("1002");
        consignar(origen, "1000");

        transaccionService.transferir(transferencia(origen, destino, "400"));

        assertEquals(new BigDecimal("600.00"), saldo(origen));
        assertEquals(new BigDecimal("400.00"), saldo(destino));
    }

    @Test
    void siFallaAMitadDeCaminoSeDeshaceTodo() {
        Cuenta origen = cuentaDeNuevoCliente("2001");
        Cuenta destino = cuentaDeNuevoCliente("2002");
        consignar(origen, "1000");

        // Provocamos un error despues de haber cambiado los saldos
        doThrow(new RuntimeException("fallo simulado"))
                .when(movimientoRepository).save(any(Movimiento.class));

        assertThrows(RuntimeException.class, () -> transaccionService
                .transferir(transferencia(origen, destino, "400")));

        // ACID (atomicidad): @Transactional hizo rollback
        assertEquals(new BigDecimal("1000.00"), saldo(origen));
        assertEquals(new BigDecimal("0.00"), saldo(destino));
    }
}
