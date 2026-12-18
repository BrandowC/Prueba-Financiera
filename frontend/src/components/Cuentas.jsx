import { useEffect, useState } from "react";
import { api, dinero } from "../api.js";
import { Campo, Insignia, Mensaje, useMensaje } from "./ui.jsx";

export default function Cuentas() {
  const [cuentas, setCuentas] = useState([]);
  const [clientes, setClientes] = useState([]);
  const [form, setForm] = useState({
    tipoCuenta: "AHORROS",
    clienteId: "",
    exentaGMF: false,
  });
  const { mensaje, ok, error, limpiar } = useMensaje();

  const cargar = () => {
    api.cuentas.listar().then(setCuentas).catch(error);
    api.clientes.listar().then(setClientes).catch(error);
  };
  useEffect(() => {
    cargar();
  }, []);

  const crear = async (e) => {
    e.preventDefault();
    limpiar();
    try {
      const c = await api.cuentas.crear({
        tipoCuenta: form.tipoCuenta,
        clienteId: Number(form.clienteId),
        exentaGMF: form.exentaGMF,
      });
      ok(`Cuenta creada. Número: ${c.numeroCuenta}`);
      setForm({ ...form, clienteId: "" });
      cargar();
    } catch (err) {
      error(err);
    }
  };

  const cambiarEstado = async (cuenta, accion) => {
    limpiar();
    try {
      await api.cuentas.cambiarEstado(cuenta.id, accion);
      ok(`Cuenta ${cuenta.numeroCuenta}: ${accion} aplicado.`);
      cargar();
    } catch (err) {
      error(
        accion === "cancelar"
          ? new Error("No se pudo cancelar: la cuenta debe tener saldo 0.")
          : err,
      );
    }
  };

  return (
    <section>
      <Mensaje mensaje={mensaje} />
      <form className="card form" onSubmit={crear}>
        <h2>Nueva cuenta</h2>
        <div className="grid">
          <Campo label="Tipo de cuenta">
            <select
              value={form.tipoCuenta}
              onChange={(e) => setForm({ ...form, tipoCuenta: e.target.value })}
            >
              <option value="AHORROS">Ahorros (inicia por 53)</option>
              <option value="CORRIENTE">Corriente (inicia por 33)</option>{" "}
            </select>
          </Campo>
          <Campo label="Cliente">
            <select
              value={form.clienteId}
              onChange={(e) => setForm({ ...form, clienteId: e.target.value })}
              required
            >
              <option value="">Seleccione…</option>
              {clientes.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombres} {c.apellido} ({c.numeroIdentificacion})
                </option>
              ))}
            </select>
          </Campo>
          <label className="check">
            <input
              type="checkbox"
              checked={form.exentaGMF}
              onChange={(e) =>
                setForm({ ...form, exentaGMF: e.target.checked })
              }
            />
            Exenta de GMF
          </label>
        </div>
        <div className="acciones">
          <button className="btn primary" type="submit">
            Crear cuenta
          </button>
        </div>
      </form>

      <div className="card">
        <h2>Cuentas ({cuentas.length})</h2>
        <div className="tabla-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Número</th>
                <th>Tipo</th>
                <th>Titular</th>
                <th>Saldo</th>
                <th>Estado</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {cuentas.length === 0 && (
                <tr>
                  <td colSpan="7" className="vacio">
                    Aún no hay cuentas.
                  </td>
                </tr>
              )}
              {cuentas.map((c) => (
                <tr key={c.id}>
                  <td>{c.id}</td>
                  <td className="mono">{c.numeroCuenta}</td>
                  <td>{c.tipoCuenta}</td>
                  <td>
                    {c.cliente
                      ? `${c.cliente.nombres} ${c.cliente.apellido}`
                      : "-"}
                  </td>
                  <td className="num">{dinero(c.saldo)}</td>
                  <td>
                    <Insignia valor={c.estado} />
                  </td>
                  <td className="fila-acciones">
                    {c.estado !== "CANCELADA" && (
                      <>
                        {c.estado === "ACTIVA" ? (
                          <button
                            className="btn small"
                            onClick={() => cambiarEstado(c, "inactivar")}
                          >
                            Inactivar
                          </button>
                        ) : (
                          <button
                            className="btn small"
                            onClick={() => cambiarEstado(c, "activar")}
                          >
                            Activar
                          </button>
                        )}
                        <button
                          className="btn small danger"
                          onClick={() => cambiarEstado(c, "cancelar")}
                        >
                          Cancelar
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}
