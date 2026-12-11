import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import api from '../../api/axiosInstance'

const normalizarCicloNum = (ciclo) => {
  if (!ciclo) return ''
  const c = String(ciclo).trim().toUpperCase().replace('CICLO', '').trim()
  const mapa = { '1': '1', 'I': '1', '2': '2', 'II': '2', '3': '3', 'III': '3', '4': '4', 'IV': '4', '5': '5', 'V': '5', '6': '6', 'VI': '6' }
  return mapa[c] || c
}

const generarSecciones = (cantidad) => {
  const n = Math.max(1, Math.min(10, parseInt(cantidad, 10) || 4))
  return Array.from({ length: n }, (_, i) => String.fromCharCode(65 + i))
}

const claveCelda = (especialidad, ciclo, grupo) =>
  `${(especialidad || '').trim().toLowerCase()}||${normalizarCicloNum(ciclo)}||${(grupo || '').trim().toUpperCase()}`

export default function EditarTutor() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [form, setForm] = useState({
    nombre: '', apellido: '', telefono: '', email: ''
  })
  const [tutorRol, setTutorRol] = useState('TUTOR')
  const [habilitadoPeriodoActivo, setHabilitadoPeriodoActivo] = useState(true)
  const [habilitandoPeriodo, setHabilitandoPeriodo] = useState(false)
  const [carrerasCatalogo, setCarrerasCatalogo] = useState([])
  const [periodoActivo, setPeriodoActivo] = useState('2026-II')
  const [seleccionadas, setSeleccionadas] = useState([]) // [{ especialidad, ciclo, grupo }]
  const [ocupadasPorOtro, setOcupadasPorOtro] = useState({}) // { claveCelda: tutorNombre }
  const [cargandoDatos, setCargandoDatos] = useState(true)
  const [errorCarga, setErrorCarga] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [advertenciaConfirmacion, setAdvertenciaConfirmacion] = useState('')

  const cargarAsignaciones = async (periodo) => {
    const [resTutorAsg, resTodasAsg] = await Promise.all([
      api.get(`/api/v1/admin/asignaciones/tutor/${id}`),
      api.get(`/api/v1/admin/asignaciones?periodo=${encodeURIComponent(periodo)}`)
    ])

    const propias = Array.isArray(resTutorAsg.data) ? resTutorAsg.data : []
    const propiasIds = new Set(propias.map(a => a.id))
    const propiasClaves = new Set()

    const itemsPropios = propias.map(a => {
      const item = {
        especialidad: a.especialidad,
        ciclo: normalizarCicloNum(a.ciclo) || a.ciclo,
        grupo: (a.grupo || '').trim().toUpperCase()
      }
      propiasClaves.add(claveCelda(item.especialidad, item.ciclo, item.grupo))
      return item
    })
    setSeleccionadas(itemsPropios)

    const todas = Array.isArray(resTodasAsg.data) ? resTodasAsg.data : []
    const mapaOcupadas = {}
    todas.forEach(a => {
      if (propiasIds.has(a.id)) return
      const key = claveCelda(a.especialidad, a.ciclo, a.grupo)
      if (!propiasClaves.has(key)) {
        mapaOcupadas[key] = a.tutorNombre || `Tutor #${a.tutorId}`
      }
    })
    setOcupadasPorOtro(mapaOcupadas)
  }

  useEffect(() => {
    let activo = true
    const init = async () => {
      try {
        setCargandoDatos(true)
        const [resTutor, resCarreras, resPeriodo] = await Promise.all([
          api.get(`/api/v1/admin/tutores/${id}`),
          api.get('/api/v1/carreras'),
          api.get('/api/v1/periodo-activo')
        ])
        if (!activo) return

        const t = resTutor.data.data
        setForm({
          nombre: t.nombre || '',
          apellido: t.apellido || '',
          telefono: t.telefono || '',
          email: t.email || ''
        })
        setTutorRol(t.rol || 'TUTOR')
        setHabilitadoPeriodoActivo(t.rol === 'ADMIN' ? true : Boolean(t.habilitadoPeriodoActivo))

        const catalogo = resCarreras.data?.data || []
        setCarrerasCatalogo(Array.isArray(catalogo) ? catalogo : [])

        const pActivo = resPeriodo.data?.data?.periodo || resPeriodo.data?.periodo || '2026-II'
        setPeriodoActivo(pActivo)

        await cargarAsignaciones(pActivo)
      } catch (err) {
        if (activo) {
          setErrorCarga(err.response?.data?.message || 'No se pudieron cargar los datos del tutor y sus carreras.')
        }
      } finally {
        if (activo) setCargandoDatos(false)
      }
    }
    init()
    return () => { activo = false }
  }, [id])

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value })
  }

  const estaMarcada = (especialidad, ciclo, grupo) => {
    const key = claveCelda(especialidad, ciclo, grupo)
    return seleccionadas.some(it => claveCelda(it.especialidad, it.ciclo, it.grupo) === key)
  }

  const toggleCasilla = (especialidad, ciclo, grupo) => {
    setAdvertenciaConfirmacion('')
    setError('')
    setMensaje('')
    const key = claveCelda(especialidad, ciclo, grupo)
    setSeleccionadas(prev => {
      const existe = prev.some(it => claveCelda(it.especialidad, it.ciclo, it.grupo) === key)
      if (existe) {
        return prev.filter(it => claveCelda(it.especialidad, it.ciclo, it.grupo) !== key)
      }
      return [...prev, { especialidad, ciclo: String(ciclo), grupo }]
    })
  }

  const guardarCambios = async (confirmarConEntrevistas = false) => {
    setError('')
    setMensaje('')
    try {
      setLoading(true)
      await api.put(`/api/v1/admin/tutores/${id}`, {
        nombre: form.nombre,
        apellido: form.apellido,
        telefono: form.telefono,
        email: form.email
      })

      const resSync = await api.put(`/api/v1/admin/asignaciones/tutor/${id}/sincronizar`, {
        items: seleccionadas,
        confirmarConEntrevistas
      })

      if (resSync.data?.confirmacionRequerida) {
        setAdvertenciaConfirmacion(resSync.data.advertencia || 'Este tutor ya tiene entrevistas registradas en ese grupo. ¿Confirmas eliminarlo?')
        return
      }

      setAdvertenciaConfirmacion('')
      await cargarAsignaciones(periodoActivo)
      setMensaje(`Tutor y asignaciones del periodo ${periodoActivo} actualizados correctamente.`)
    } catch (err) {
      setError(err.response?.data?.message || 'Error al actualizar tutor y sus asignaciones.')
    } finally {
      setLoading(false)
    }
  }

  const handleSubmit = (e) => {
    e.preventDefault()
    guardarCambios(false)
  }

  return (
    <div className="smre-card" style={{ maxWidth: '920px', margin: '0 auto' }}>
      <div className="smre-title-container">
        <div>
          <h1>Editar Tutor</h1>
          <p>Modifica la información del tutor y sus secciones asignadas para el periodo activo ({periodoActivo}).</p>
        </div>
      </div>

      <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '14px' }}>
          <div>
            <label style={{ display: 'block', marginBottom: '6px', fontSize: '12px', fontWeight: '700' }}>Nombre:</label>
            <input name="nombre" value={form.nombre} onChange={handleChange} required placeholder="Ej: Eduardo" className="smre-input" />
          </div>
          <div>
            <label style={{ display: 'block', marginBottom: '6px', fontSize: '12px', fontWeight: '700' }}>Apellido:</label>
            <input name="apellido" value={form.apellido} onChange={handleChange} required placeholder="Ej: Tutor" className="smre-input" />
          </div>
          <div>
            <label style={{ display: 'block', marginBottom: '6px', fontSize: '12px', fontWeight: '700' }}>Teléfono:</label>
            <input name="telefono" value={form.telefono} onChange={handleChange} required placeholder="Ej: 999999999" className="smre-input" />
          </div>
          <div>
            <label style={{ display: 'block', marginBottom: '6px', fontSize: '12px', fontWeight: '700' }}>Email institucional:</label>
            <input
              name="email"
              type="email"
              value={form.email}
              disabled
              className="smre-input"
              style={{ backgroundColor: '#f3f4f6', color: '#6b7280', cursor: 'not-allowed' }}
            />
          </div>
        </div>

        <fieldset
          disabled={tutorRol !== 'ADMIN' && !habilitadoPeriodoActivo}
          style={{ border: '1px solid #d1d5db', borderRadius: '10px', padding: '16px', opacity: (tutorRol !== 'ADMIN' && !habilitadoPeriodoActivo) ? 0.65 : 1 }}
        >
          <legend style={{ padding: '0 8px', fontWeight: '700', fontSize: '14px' }}>
            Carreras, ciclos y secciones asignadas — Periodo {periodoActivo}
          </legend>
          {tutorRol !== 'ADMIN' && !habilitadoPeriodoActivo && (
            <div style={{
              backgroundColor: '#fffbeb', border: '1px solid #f59e0b', color: '#92400e',
              padding: '12px 14px', borderRadius: '8px', marginBottom: '14px', fontSize: '13px',
              display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '12px', flexWrap: 'wrap'
            }}>
              <span>
                Este tutor <strong>no está habilitado</strong> en el periodo activo ({periodoActivo}). Habilítalo primero para poder asignarle clases.
              </span>
              <button
                type="button"
                disabled={habilitandoPeriodo}
                onClick={async () => {
                  try {
                    setHabilitandoPeriodo(true)
                    await api.put(`/api/v1/admin/tutores/${id}/periodo-activo?habilitado=true&confirmar=false`)
                    setHabilitadoPeriodoActivo(true)
                    setMensaje(`Tutor habilitado en el periodo ${periodoActivo}. Ya puedes asignarle clases.`)
                  } catch (err) {
                    setError(err.response?.data?.message || 'No se pudo habilitar al tutor en el periodo.')
                  } finally {
                    setHabilitandoPeriodo(false)
                  }
                }}
                className="smre-btn-primary"
                style={{ backgroundColor: '#0284c7', padding: '6px 12px', fontSize: '12px' }}
              >
                {habilitandoPeriodo ? 'Habilitando...' : 'Habilitar en este periodo'}
              </button>
            </div>
          )}
          <p style={{ margin: '0 0 14px', fontSize: '12px', color: '#6b7280' }}>
            Marca las casillas (Ciclo × Sección) que corresponden a este tutor en el periodo activo. Las asignaciones de periodos anteriores se mantienen intactas.
          </p>

          {cargandoDatos ? (
            <p style={{ margin: 0, fontSize: '13px', color: '#6b7280' }}>Cargando catálogo de carreras y asignaciones...</p>
          ) : errorCarga ? (
            <p className="smre-alert-danger">{errorCarga}</p>
          ) : carrerasCatalogo.length === 0 ? (
            <p style={{ margin: 0, fontSize: '13px', color: '#6b7280' }}>No hay carreras registradas en el catálogo.</p>
          ) : (
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(380px, 1fr))', gap: '14px' }}>
              {carrerasCatalogo.map(carrera => {
                const duracion = Math.max(1, carrera.duracionCiclos || 6)
                const ciclos = Array.from({ length: duracion }, (_, idx) => String(idx + 1))
                const secciones = generarSecciones(carrera.cantidadSecciones || 4)

                return (
                  <div
                    key={carrera.id || carrera.nombre}
                    style={{
                      border: '1px solid #e2e8f0',
                      borderRadius: '8px',
                      padding: '12px',
                      backgroundColor: '#f8fafc'
                    }}
                  >
                    <div style={{ fontWeight: '700', fontSize: '13px', color: '#0f172a', marginBottom: '8px' }}>
                      {carrera.nombre}
                      <span style={{ fontWeight: '500', fontSize: '11px', color: '#64748b', marginLeft: '6px' }}>
                        ({duracion} ciclos, {secciones.length} sec.)
                      </span>
                    </div>

                    <div style={{ overflowX: 'auto' }}>
                      <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '12px', textAlign: 'center' }}>
                        <thead>
                          <tr style={{ borderBottom: '1px solid #cbd5e1', backgroundColor: '#eef2f7' }}>
                            <th style={{ padding: '4px 6px', textAlign: 'left' }}>Ciclo</th>
                            {secciones.map(sec => (
                              <th key={sec} style={{ padding: '4px 6px' }}>{sec}</th>
                            ))}
                          </tr>
                        </thead>
                        <tbody>
                          {ciclos.map(ciclo => (
                            <tr key={ciclo} style={{ borderBottom: '1px solid #e2e8f0' }}>
                              <td style={{ padding: '4px 6px', textAlign: 'left', fontWeight: '600', color: '#334155' }}>
                                Ciclo {ciclo}
                              </td>
                              {secciones.map(sec => {
                                const marcada = estaMarcada(carrera.nombre, ciclo, sec)
                                const ocupada = ocupadasPorOtro[claveCelda(carrera.nombre, ciclo, sec)]
                                return (
                                  <td
                                    key={sec}
                                    style={{ padding: '4px 6px' }}
                                    title={ocupada ? `Asignado a: ${ocupada}` : `${carrera.nombre} - Ciclo ${ciclo} - Sección ${sec}`}
                                  >
                                    <input
                                      type="checkbox"
                                      checked={marcada}
                                      disabled={Boolean(ocupada) && !marcada}
                                      onChange={() => toggleCasilla(carrera.nombre, ciclo, sec)}
                                      style={{ cursor: ocupada && !marcada ? 'not-allowed' : 'pointer' }}
                                    />
                                    {ocupada && !marcada && (
                                      <span style={{ display: 'block', fontSize: '9px', color: '#b45309', lineHeight: 1.1 }}>
                                        {ocupada.split(' ')[0]}
                                      </span>
                                    )}
                                  </td>
                                )
                              })}
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                )
              })}
            </div>
          )}
        </fieldset>

        {advertenciaConfirmacion && (
          <div style={{
            backgroundColor: '#fffbeb',
            border: '1px solid #f59e0b',
            color: '#92400e',
            padding: '14px 16px',
            borderRadius: '8px',
            fontSize: '13px'
          }}>
            <p style={{ margin: '0 0 10px', fontWeight: '600' }}>⚠️ {advertenciaConfirmacion}</p>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button
                type="button"
                disabled={loading}
                onClick={() => guardarCambios(true)}
                style={{
                  backgroundColor: '#d97706',
                  color: '#ffffff',
                  border: 'none',
                  padding: '7px 14px',
                  borderRadius: '6px',
                  fontSize: '12px',
                  fontWeight: '700',
                  cursor: 'pointer'
                }}
              >
                Sí, confirmar y guardar
              </button>
              <button
                type="button"
                disabled={loading}
                onClick={() => setAdvertenciaConfirmacion('')}
                style={{
                  backgroundColor: '#e2e8f0',
                  color: '#334155',
                  border: 'none',
                  padding: '7px 14px',
                  borderRadius: '6px',
                  fontSize: '12px',
                  fontWeight: '600',
                  cursor: 'pointer'
                }}
              >
                Cancelar
              </button>
            </div>
          </div>
        )}

        {mensaje && <p className="smre-alert-success">{mensaje}</p>}
        {error && <p className="smre-alert-danger">{error}</p>}

        <div style={{ display: 'flex', gap: '12px', justifyContent: 'center', marginTop: '10px' }}>
          <button
            type="button"
            onClick={() => navigate('/admin/tutores')}
            className="smre-btn-primary"
            style={{ backgroundColor: '#6c757d' }}
          >
            Cancelar
          </button>
          <button
            type="submit"
            disabled={loading || cargandoDatos}
            className="smre-btn-primary"
          >
            {loading ? 'Guardando...' : 'Guardar Cambios'}
          </button>
        </div>
      </form>
    </div>
  )
}
