import { useEffect, useState } from 'react'
import { api } from '../api.js'
import { Campo, Mensaje, useMensaje } from './ui.jsx'

const VACIO = {
  tipoIdentificacion: 'CC',
  numeroIdentificacion: '',
  nombres: '',
  apellido: '',
  correoElectronico: '',
  fechaNacimiento: '',
}

export default function Clientes() {
  const [lista, setLista] = useState([])
  const [form, setForm] = useState(VACIO)
  const [editando, setEditando] = useState(null)
  const { mensaje, ok, error, limpiar } = useMensaje()

  const cargar = () => api.clientes.listar().then(setLista).catch(error)
  useEffect(() => { cargar() }, [])

  const cambiar = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const guardar = async (e) => {
    e.preventDefault()
    limpiar()
    try {
      if (editando) {
        await api.clientes.actualizar(editando, form)
        ok('Cliente actualizado.')
      } else {
        await api.clientes.crear(form)
        ok('Cliente creado.')
      }
      cancelar(false)
      cargar()
    } catch (err) { error(err) }
  }

  const editar = (c) => {
    setEditando(c.id)
    setForm({
      tipoIdentificacion: c.tipoIdentificacion,
      numeroIdentificacion: c.numeroIdentificacion,
      nombres: c.nombres,
      apellido: c.apellido,
      correoElectronico: c.correoElectronico,
      fechaNacimiento: c.fechaNacimiento,
    })
    limpiar()
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const cancelar = (limpiarMsg = true) => {
    setEditando(null)
    setForm(VACIO)
    if (limpiarMsg) limpiar()
  }

  const eliminar = async (c) => {
    if (!window.confirm(`¿Eliminar a ${c.nombres} ${c.apellido}?`)) return
    limpiar()
    try {
      await api.clientes.eliminar(c.id)
      ok('Cliente eliminado.')
      cargar()
    } catch (err) {
      error(new Error('No se pudo eliminar: el cliente tiene cuentas vinculadas o no existe.'))
    }
  }

  return (
    <section>
      <Mensaje mensaje={mensaje} />
      <form className="card form" onSubmit={guardar}>
        <h2>{editando ? `Editar cliente #${editando}` : 'Nuevo cliente'}</h2>
        <div className="grid">
          <Campo label="Tipo de identificación">
            <select name="tipoIdentificacion" value={form.tipoIdentificacion} onChange={cambiar}>
              <option>CC</option><option>CE</option><option>TI</option><option>NIT</option><option>PA</option>
            </select>
          </Campo>
          <Campo label="Número de identificación">
            <input name="numeroIdentificacion" value={form.numeroIdentificacion} onChange={cambiar} required />
          </Campo>
          <Campo label="Nombres">
            <input name="nombres" value={form.nombres} onChange={cambiar} minLength={2} required />
          </Campo>
          <Campo label="Apellido">
            <input name="apellido" value={form.apellido} onChange={cambiar} minLength={2} required />
          </Campo>
          <Campo label="Correo electrónico">
            <input type="email" name="correoElectronico" value={form.correoElectronico} onChange={cambiar} required />
          </Campo>
          <Campo label="Fecha de nacimiento">
            <input type="date" name="fechaNacimiento" value={form.fechaNacimiento} onChange={cambiar} required />
          </Campo>
        </div>
        <div className="acciones">
          <button className="btn primary" type="submit">{editando ? 'Guardar cambios' : 'Crear cliente'}</button>
          {editando && <button className="btn" type="button" onClick={() => cancelar()}>Cancelar</button>}
        </div>
      </form>

      <div className="card">
        <h2>Clientes ({lista.length})</h2>
        <div className="tabla-wrap">
          <table>
            <thead>
              <tr><th>ID</th><th>Identificación</th><th>Nombre</th><th>Correo</th><th>Nacimiento</th><th></th></tr>
            </thead>
            <tbody>
              {lista.length === 0 && <tr><td colSpan="6" className="vacio">Aún no hay clientes.</td></tr>}
              {lista.map((c) => (
                <tr key={c.id}>
                  <td>{c.id}</td>
                  <td>{c.tipoIdentificacion} {c.numeroIdentificacion}</td>
                  <td>{c.nombres} {c.apellido}</td>
                  <td>{c.correoElectronico}</td>
                  <td>{c.fechaNacimiento}</td>
                  <td className="fila-acciones">
                    <button className="btn small" onClick={() => editar(c)}>Editar</button>
                    <button className="btn small danger" onClick={() => eliminar(c)}>Eliminar</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  )
}
