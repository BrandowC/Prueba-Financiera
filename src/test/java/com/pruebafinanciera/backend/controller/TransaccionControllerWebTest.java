package com.pruebafinanciera.backend.controller;

import com.pruebafinanciera.backend.entity.Transaccion;
import com.pruebafinanciera.backend.enums.TipoTransaccion;
import com.pruebafinanciera.backend.service.TransaccionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba WEB: revisa la ruta, el JSON, las validaciones y el codigo HTTP
@WebMvcTest(TransaccionController.class)
class TransaccionControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransaccionService transaccionService;

    @Test
    void transferenciaValidaResponde200() throws Exception {
        Transaccion transaccion = new Transaccion();
        transaccion.setTipo(TipoTransaccion.TRANSFERENCIA);
        when(transaccionService.transferir(any())).thenReturn(transaccion);

        mockMvc.perform(post("/api/transacciones/transferencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cuentaOrigen":"5300000001","cuentaDestino":"5300000002","monto":100}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("TRANSFERENCIA"));
    }

    @Test
    void montoEnCeroResponde400YNoLlamaAlService() throws Exception {
        mockMvc.perform(post("/api/transacciones/retiro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":"5300000001","monto":0}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transaccionService);
    }
}
