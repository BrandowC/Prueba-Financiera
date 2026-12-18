package com.pruebafinanciera.backend.repository;

import com.pruebafinanciera.backend.entity.Cliente;
import com.pruebafinanciera.backend.entity.Cuenta;
import com.pruebafinanciera.backend.enums.EstadoCuenta;
import com.pruebafinanciera.backend.enums.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de REPOSITORIO: usa una base H2 en memoria y deshace todo al terminar
@DataJpaTest
class CuentaRepositoryTest {

    @Autowired
    private CuentaRepository cuentaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Test
    void debeEncontrarLaCuentaPorNumeroYPorCliente() {
        Cliente cliente = new Cliente();
        cliente.setTipoIdentificacion("CC");
        cliente.setNumeroIdentificacion("123");
        cliente.setNombres("Ana");
        cliente.setApellido("Lopez");
        cliente.setCorreoElectronico("ana@example.com");
        cliente.setFechaNacimiento(LocalDate.now().minusYears(30));
        clienteRepository.save(cliente);

        Cuenta cuenta = new Cuenta();
        cuenta.setTipoCuenta(TipoCuenta.AHORROS);
        cuenta.setNumeroCuenta("5300000001");
        cuenta.setEstado(EstadoCuenta.ACTIVA);
        cuenta.setCliente(cliente);
        cuentaRepository.save(cuenta);

        assertTrue(cuentaRepository.findByNumeroCuenta("5300000001").isPresent());
        assertTrue(cuentaRepository.existsByClienteId(cliente.getId()));
        assertFalse(cuentaRepository.existsByNumeroCuenta("0000000000"));
    }
}
