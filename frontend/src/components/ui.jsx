import { useCallback, useState } from 'react'

export function Mensaje({ mensaje }) {
  if (!mensaje) return null
  return <div className={`msg ${mensaje.tipo}`}>{mensaje.texto}</div>
}

// Hook para mostrar mensajes de éxito o error
export function useMensaje() {
  const [mensaje, setMensaje] = useState(null)
  const ok = useCallback((texto) => setMensaje({ tipo: 'ok', texto }), [])
  const error = useCallback((e) => setMensaje({ tipo: 'error', texto: e.message }), [])
  const limpiar = useCallback(() => setMensaje(null), [])
  return { mensaje, ok, error, limpiar }
}

export function Campo({ label, children }) {
  return (
    <label className="campo">
      <span>{label}</span>
      {children}
    </label>
  )
}

export function Insignia({ valor }) {
  return <span className={`badge ${String(valor).toLowerCase()}`}>{valor}</span>
}
