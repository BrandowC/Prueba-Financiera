// Cliente HTTP del backend. El backend no envía mensajes de error detallados,
// así que se traducen según el código de estado.
const MENSAJES = {
  400: 'Datos inválidos: revise los campos (por ejemplo, el cliente debe ser mayor de edad y el correo válido).',
  404: 'No se encontró el registro solicitado.',
  409: 'Conflicto con los datos existentes.',
  500: 'La operación no cumple las reglas del negocio (saldo insuficiente, cuenta no activa, registros vinculados, etc.).',
}

async function request(method, path, body) {
  let res
  try {
    res = await fetch(`/api${path}`, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error('No hay conexión con el backend.')
  }
  const text = await res.text()
  const data = text ? safeJson(text) : null
  if (!res.ok) {
    throw new Error(data?.message || MENSAJES[res.status] || `Error ${res.status}`)
  }
  return data
}

function safeJson(text) {
  try { return JSON.parse(text) } catch { return null }
}

export const api = {
  clientes: {
    listar: () => request('GET', '/clientes'),
    crear: (c) => request('POST', '/clientes', c),
    actualizar: (id, c) => request('PUT', `/clientes/${id}`, c),
    eliminar: (id) => request('DELETE', `/clientes/${id}`),
  },
  cuentas: {
    listar: () => request('GET', '/cuentas'),
    crear: (c) => request('POST', '/cuentas', c),
    cambiarEstado: (id, accion) => request('PATCH', `/cuentas/${id}/${accion}`),
  },
  transacciones: {
    consignar: (b) => request('POST', '/transacciones/consignacion', b),
    retirar: (b) => request('POST', '/transacciones/retiro', b),
    transferir: (b) => request('POST', '/transacciones/transferencia', b),
    movimientos: (cuentaId) => request('GET', `/transacciones/cuenta/${cuentaId}/movimientos`),
  },
}

export const dinero = (n) =>
  new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 }).format(n ?? 0)

export const fechaHora = (s) => (s ? new Date(s).toLocaleString('es-CO') : '-')
