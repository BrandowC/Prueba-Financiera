import { useEffect, useState } from 'react'
import { api, dinero, fechaHora } from '../api.js'
import { Campo, Insignia, Mensaje, useMensaje } from './ui.jsx'

export default function Transacciones() {
  const [cuentas, setCuentas] = useState([])
  const [tipo, setTipo] = useState('consignacion')
  const [form, setForm] = useState({ numeroCuenta: '', cuentaOrigen: '', cuentaDestino: '', monto: '' })
  const [cuentaMov, setCuentaMov] = useState('')
  const [movimientos, setMovimientos] = useState(null)
  const { mensaje, ok, error, limpiar } = useMensaje()

  const cargarCuentas = () => api.cuentas.listar().then(setCuentas).catch(error)
  useEffect(() => { cargarCuentas() }, [])

  const set = (campo) => (e) => setForm({ ...form, [campo]: e.target.value })

  const enviar = async (e) => {
    e.preventDefault()
    limpiar()
    const monto = Number(form.monto)
    try {
      if (tipo === 'consignacion') await api.transacciones.consignar({ numeroCuenta: form.numeroCuenta, monto })
      if (tipo === 'retiro') await api.transacciones.retirar({ numeroCuenta: form.numeroCuenta, monto })
      if (tipo === 'transferencia')
        await api.transacciones.transferir({ cuentaOrigen: form.cuentaOrigen, cuentaDestino: form.cuentaDestino, monto })
      ok(`${tipo[0].toUpperCase() + tipo.slice(1)} realizada por ${dinero(monto)}.`)
      setForm({ ...form, monto: '' })
      cargarCuentas()
      if (cuentaMov) verMovimientos(cuentaMov)
    } catch (err) { error(err) }
  }

  const verMovimientos = async (id) => {
    setCuentaMov(id)
    if (!id) return setMovimientos(null)
    try {
      setMovimientos(await api.transacciones.movimientos(id))
    } catch (err) { error(err) }
  }

  const selectorCuenta = (valor, onChange) => (
    <select value={valor} onChange={onChange} required>
      <option value="">Seleccione…</option>
      {cuentas.filter((c) => c.estado !== 'CANCELADA').map((c) => (
        <option key={c.id} value={c.numeroCuenta}>
          {c.numeroCuenta} - {c.cliente?.nombres} ({dinero(c.saldo)})
        </option>
      ))}
    </select>
  )

  return (
    <section>
      <Mensaje mensaje={mensaje} />
      <form className="card form" onSubmit={enviar}>
        <h2>Nueva transacción</h2>
        <div className="segmentos">
          {['consignacion', 'retiro', 'transferencia'].map((t) => (
            <button type="button" key={t} className={t === tipo ? 'seg active' : 'seg'} onClick={() => { setTipo(t); limpiar() }}>
              {t[0].toUpperCase() + t.slice(1)}
            </button>
          ))}
        </div>
        <div className="grid">
          {tipo !== 'transferencia' ? (
            <Campo label="Cuenta">{selectorCuenta(form.numeroCuenta, set('numeroCuenta'))}</Campo>
          ) : (
            <>
              <Campo label="Cuenta origen">{selectorCuenta(form.cuentaOrigen, set('cuentaOrigen'))}</Campo>
              <Campo label="Cuenta destino">{selectorCuenta(form.cuentaDestino, set('cuentaDestino'))}</Campo>
            </>
          )}
          <Campo label="Monto (COP)">
            <input type="number" min="1" step="any" value={form.monto} onChange={set('monto')} required />
          </Campo>
        </div>
        <div className="acciones">
          <button className="btn primary" type="submit">Ejecutar {tipo}</button>
        </div>
      </form>

      <div className="card">
        <h2>Movimientos de una cuenta</h2>
        <Campo label="Cuenta">
          <select value={cuentaMov} onChange={(e) => verMovimientos(e.target.value)}>
            <option value="">Seleccione…</option>
            {cuentas.map((c) => (
              <option key={c.id} value={c.id}>{c.numeroCuenta} - {c.cliente?.nombres}</option>
            ))}
          </select>
        </Campo>
        {movimientos && (
          <div className="tabla-wrap">
            <table>
              <thead>
                <tr><th>Fecha</th><th>Tipo</th><th>Transacción</th><th>Monto</th><th>Saldo anterior</th><th>Saldo posterior</th></tr>
              </thead>
              <tbody>
                {movimientos.length === 0 && <tr><td colSpan="6" className="vacio">Sin movimientos.</td></tr>}
                {movimientos.map((m) => (
                  <tr key={m.id}>
                    <td>{fechaHora(m.fecha)}</td>
                    <td><Insignia valor={m.tipo} /></td>
                    <td>{m.transaccion?.tipo}</td>
                    <td className="num">{dinero(m.monto)}</td>
                    <td className="num">{dinero(m.saldoAnterior)}</td>
                    <td className="num">{dinero(m.saldoPosterior)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  )
}
