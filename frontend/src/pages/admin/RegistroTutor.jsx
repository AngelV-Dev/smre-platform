import { useState, useEffect } from 'react'
import api from '../../api/axiosInstance'

export default function RegistroTutor() {
  const [form, setForm] = useState({
    email: '', nombre: '', apellido: '', apellidoMaterno: '', telefono: '', rol: 'TUTOR'
  })
  const [correosDisponibles, setCorreosDisponibles] = useState([])
  const [cargandoCorreos, setCargandoCorreos] = useState(true)
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const cargarCorreos = async () => {
    try {
      setCargandoCorreos(true)
      const res = await api.get('/api/v1/admin/emails-matriculados/disponibles')
      const lista = res.data?.data || res.data || []
      const emails = Array.isArray(lista) ? lista : []
      setCorreosDisponibles(emails)
      if (emails.length > 0) {
        setForm(prev => ({ ...prev, email: prev.email || emails[0] }))
      } else {
        setForm(prev => ({ ...prev, email: '' }))
      }
    } catch (err) {
      console.error(err)
      setError('Error al cargar correos matriculados disponibles.')
    } finally {
      setCargandoCorreos(false)
    }
  }

  useEffect(() => {
    cargarCorreos()
  }, [])

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value })
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setMensaje('')

    if (!form.email) {
      setError('Debes seleccionar un correo institucional matriculado.')
      return
    }

    try {
      setLoading(true)
      const apellidoCompleto = (form.apellido + ' ' + (form.apellidoMaterno || '')).trim()
      await api.post('/api/v1/admin/tutores', {
        nombre: form.nombre.trim(),
        apellido: apellidoCompleto,
        email: form.email.trim().toLowerCase(),
        telefono: form.telefono.trim(),
        rol: form.rol
      })
      setMensaje(`Usuario registrado correctamente con el correo institucional: ${form.email}`)
      setForm({ email: '', nombre: '', apellido: '', apellidoMaterno: '', telefono: '', rol: 'TUTOR' })
      cargarCorreos()
    } catch (err) {
      setError(err.response?.data?.message || 'Error al registrar usuario')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="smre-card" style={{ maxWidth: '600px', margin: '0 auto' }}>
      <div className="smre-title-container">
        <div>
          <h1>Nuevo Perfil de Usuario</h1>
          <p>Registra un nuevo tutor o administrador en la plataforma.</p>
        </div>
      </div>

      <form onSubmit={handleSubmit}>
        <div style={{ marginBottom: '20px' }}>
          <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>
            Correo Institucional (@tecsup.edu.pe):
          </label>
          {cargandoCorreos ? (
            <p style={{ fontSize: '13px', color: '#6b7280' }}>Cargando correos matriculados...</p>
          ) : correosDisponibles.length === 0 ? (
            <div style={{
              backgroundColor: '#fffbeb',
              border: '1px solid #fef3c7',
              color: '#b45309',
              padding: '10px 14px',
              borderRadius: '8px',
              fontSize: '13px',
              fontWeight: '500'
            }}>
              ⚠️ Primero matricula un correo en <strong>Matrícula de Correos</strong>
            </div>
          ) : (
            <select
              name="email"
              value={form.email}
              onChange={handleChange}
              required
              className="smre-select"
            >
              <option value="">-- Selecciona un correo matriculado --</option>
              {correosDisponibles.map(correo => (
                <option key={correo} value={correo}>
                  {correo}
                </option>
              ))}
            </select>
          )}
        </div>

        <div className="smre-form-grid" style={{ marginBottom: '20px' }}>
          <div>
            <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>Nombres:</label>
            <input name="nombre" value={form.nombre} onChange={handleChange} required
              placeholder="Ej: María"
              className="smre-input" />
          </div>
          <div>
            <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>Teléfono:</label>
            <input name="telefono" value={form.telefono} onChange={handleChange} required
              placeholder="Ej: 987654321"
              className="smre-input" />
          </div>
          <div>
            <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>Apellido Paterno:</label>
            <input name="apellido" value={form.apellido} onChange={handleChange} required
              placeholder="Ej: García"
              className="smre-input" />
          </div>
          <div>
            <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>Apellido Materno:</label>
            <input name="apellidoMaterno" value={form.apellidoMaterno} onChange={handleChange}
              placeholder="Ej: López"
              className="smre-input" />
          </div>
        </div>

        <div className="mb-6" style={{ marginBottom: '24px' }}>
          <label className="block text-xs font-bold text-gray-600 mb-1" style={{ display: 'block', marginBottom: '6px' }}>Rol a asignar:</label>
          <select name="rol" value={form.rol} onChange={handleChange}
            className="smre-select">
            <option value="TUTOR">Tutor</option>
            <option value="ADMIN">Admin</option>
          </select>
        </div>

        <div style={{
          backgroundColor: '#eff6ff',
          border: '1px solid #bfdbfe',
          borderRadius: '8px',
          padding: '12px 14px',
          fontSize: '12px',
          color: '#1e40af',
          marginBottom: '20px'
        }}>
          💡 <strong>Acceso institucional:</strong> primero matricula el correo en Matrícula de Correos y luego selecciónalo aquí. El ingreso es solo con Google (@tecsup.edu.pe).
        </div>

        {mensaje && <p className="smre-alert-success">{mensaje}</p>}
        {error && <p className="smre-alert-danger">{error}</p>}

        <div className="flex justify-center" style={{ display: 'flex', justifyContent: 'center', marginTop: '20px' }}>
          <button
            type="submit"
            disabled={loading || cargandoCorreos || correosDisponibles.length === 0}
            className="smre-btn-primary"
          >
            {loading ? 'Creando...' : 'Crear Perfil'}
          </button>
        </div>
      </form>
    </div>
  )
}