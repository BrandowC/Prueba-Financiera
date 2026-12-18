import { useState } from 'react'
import Clientes from './components/Clientes.jsx'
import Cuentas from './components/Cuentas.jsx'
import Transacciones from './components/Transacciones.jsx'

const TABS = [
  { id: 'clientes', label: 'Clientes', Vista: Clientes },
  { id: 'cuentas', label: 'Cuentas', Vista: Cuentas },
  { id: 'transacciones', label: 'Transacciones', Vista: Transacciones },
]

export default function App() {
  const [tab, setTab] = useState('clientes')
  const { Vista } = TABS.find((t) => t.id === tab)

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="logo">$</span>
          <div>
            <h1>Prueba Financiera</h1>
            <small>Clientes, cuentas y transacciones</small>
          </div>
        </div>
        <nav>
          {TABS.map((t) => (
            <button key={t.id} className={t.id === tab ? 'tab active' : 'tab'} onClick={() => setTab(t.id)}>
              {t.label}
            </button>
          ))}
        </nav>
      </header>
      <main>
        <Vista />
      </main>
    </div>
  )
}
