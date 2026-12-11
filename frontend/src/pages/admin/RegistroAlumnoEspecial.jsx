import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../../api/axiosInstance';
import { useDarkMode } from '../../context/DarkModeContext';
import SelectorClaseTutoria from '../../components/shared/SelectorClaseTutoria';

export default function RegistroAlumnoEspecial() {
  const navigate = useNavigate();
  const { darkMode } = useDarkMode();

  const [carreras, setCarreras] = useState([]);
  const [asignacionesPeriodo, setAsignacionesPeriodo] = useState([]);
  const [periodoActivo, setPeriodoActivo] = useState('2026-II');
  const [cargandoCatalogo, setCargandoCatalogo] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [formData, setFormData] = useState({
    codigo: '',
    email: '',
    nombre: '',
    apellido: '',
    carreraReal: '',
    carreraTutoria: ''
  });
  const [claseSeleccionada, setClaseSeleccionada] = useState(null);

  useEffect(() => {
    const cargarCatalogo = async () => {
      try {
        setCargandoCatalogo(true);
        const [resCarreras, resPeriodo] = await Promise.all([
          api.get('/api/v1/carreras'),
          api.get('/api/v1/periodo-activo')
        ]);
        const listCarreras = resCarreras.data?.data || [];
        setCarreras(Array.isArray(listCarreras) ? listCarreras : []);

        const pActivo = resPeriodo.data?.data?.periodo || resPeriodo.data?.periodo || '2026-II';
        setPeriodoActivo(pActivo);

        const resAsg = await api.get(`/api/v1/admin/asignaciones?periodo=${encodeURIComponent(pActivo)}`);
        setAsignacionesPeriodo(Array.isArray(resAsg.data) ? resAsg.data : []);
      } catch {
        setCarreras([]);
        setAsignacionesPeriodo([]);
      } finally {
        setCargandoCatalogo(false);
      }
    };
    cargarCatalogo();
  }, []);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setError('');
    setFormData(prev => ({ ...prev, [name]: value }));
    if (name === 'carreraTutoria') {
      setClaseSeleccionada(null);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (
      !formData.codigo.trim() ||
      !formData.email.trim() ||
      !formData.nombre.trim() ||
      !formData.apellido.trim() ||
      !formData.carreraReal.trim() ||
      !formData.carreraTutoria.trim()
    ) {
      setError('Todos los campos marcados son obligatorios.');
      return;
    }

    const emailTrim = formData.email.trim().toLowerCase();
    if (!emailTrim.endsWith('@tecsup.edu.pe')) {
      setError('El correo del alumno debe ser institucional (@tecsup.edu.pe).');
      return;
    }

    if (!claseSeleccionada) {
      setError('Debe seleccionar una clase (Ciclo y Sección) con tutor asignado.');
      return;
    }

    try {
      setSubmitting(true);
      const payload = {
        codigo: formData.codigo.trim(),
        email: emailTrim,
        nombre: formData.nombre.trim(),
        apellido: formData.apellido.trim(),
        carreraReal: formData.carreraReal.trim(),
        carreraTutoria: formData.carreraTutoria.trim(),
        ciclo: claseSeleccionada.ciclo,
        seccion: claseSeleccionada.seccion
      };

      await api.post('/api/v1/students/especial', payload);

      setSuccess(
        `¡Alumno especial ${payload.nombre} ${payload.apellido} registrado en ${payload.carreraTutoria} - Ciclo ${payload.ciclo} - Sección ${payload.seccion} (Tutor: ${claseSeleccionada.tutorNombre}, periodo ${periodoActivo})!`
      );
      setFormData({
        codigo: '',
        email: '',
        nombre: '',
        apellido: '',
        carreraReal: '',
        carreraTutoria: ''
      });
      setClaseSeleccionada(null);
    } catch (err) {
      console.error(err);
      setError(err.response?.data?.message || 'Error al registrar el alumno especial.');
    } finally {
      setSubmitting(false);
    }
  };

  const inputStyle = {
    width: '100%',
    padding: '10px 14px',
    borderRadius: '8px',
    border: `1px solid ${darkMode ? '#334155' : '#cbd5e1'}`,
    backgroundColor: darkMode ? '#0f172a' : '#ffffff',
    color: darkMode ? '#ffffff' : '#0f172a',
    fontSize: '14px',
    boxSizing: 'border-box'
  };

  const labelStyle = {
    display: 'block',
    fontSize: '13px',
    fontWeight: '600',
    color: darkMode ? '#cbd5e1' : '#334155',
    marginBottom: '6px'
  };

  return (
    <div style={{ maxWidth: '860px', margin: '0 auto', padding: '24px' }}>
      <div style={{ marginBottom: '24px' }}>
        <h1 style={{ fontSize: '24px', fontWeight: '800', color: darkMode ? '#ffffff' : '#0f172a', margin: '0 0 6px 0' }}>
          Registro Manual de Alumno Especial
        </h1>
        <p style={{ color: darkMode ? '#94a3b8' : '#64748b', fontSize: '14px', margin: 0 }}>
          Registra un alumno especial y asígnalo a una clase con tutor del periodo activo ({periodoActivo}).
        </p>
      </div>

      {error && (
        <div style={{
          padding: '12px 16px',
          borderRadius: '8px',
          marginBottom: '20px',
          backgroundColor: '#fef2f2',
          color: '#dc2626',
          border: '1px solid #fecaca',
          fontSize: '14px'
        }}>
          {error}
        </div>
      )}

      {success && (
        <div style={{
          padding: '16px',
          borderRadius: '8px',
          marginBottom: '20px',
          backgroundColor: '#ecfdf5',
          color: '#059669',
          border: '1px solid #a7f3d0',
          fontSize: '14px',
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '12px'
        }}>
          <span>{success}</span>
          <button
            type="button"
            onClick={() => navigate('/admin/entrevistas')}
            style={{
              backgroundColor: '#059669',
              color: '#ffffff',
              border: 'none',
              padding: '6px 14px',
              borderRadius: '6px',
              fontWeight: '600',
              cursor: 'pointer',
              fontSize: '13px'
            }}
          >
            Ver en Entrevistas →
          </button>
        </div>
      )}

      <form onSubmit={handleSubmit} style={{
        backgroundColor: darkMode ? '#18233c' : '#ffffff',
        padding: '28px',
        borderRadius: '12px',
        border: `1px solid ${darkMode ? '#253652' : '#e2e8f0'}`,
        boxShadow: '0 1px 4px rgba(0,0,0,0.06)'
      }}>
        {/* 1. DATOS DEL ALUMNO */}
        <h3 style={{ fontSize: '15px', fontWeight: '700', color: darkMode ? '#38bdf8' : '#0284c7', marginBottom: '16px', borderBottom: `1px solid ${darkMode ? '#253652' : '#f1f5f9'}`, paddingBottom: '8px' }}>
          Datos del Alumno
        </h3>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px', marginBottom: '16px' }}>
          <div>
            <label style={labelStyle}>Código <span style={{ color: '#ef4444' }}>*</span></label>
            <input
              type="text"
              name="codigo"
              placeholder="Ej. ESP001 o 2026099"
              value={formData.codigo}
              onChange={handleChange}
              disabled={submitting}
              style={inputStyle}
              required
            />
          </div>

          <div>
            <label style={labelStyle}>Correo Institucional <span style={{ color: '#ef4444' }}>*</span></label>
            <input
              type="email"
              name="email"
              placeholder="alumno@tecsup.edu.pe"
              value={formData.email}
              onChange={handleChange}
              disabled={submitting}
              style={inputStyle}
              required
            />
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px', marginBottom: '22px' }}>
          <div>
            <label style={labelStyle}>Nombres <span style={{ color: '#ef4444' }}>*</span></label>
            <input
              type="text"
              name="nombre"
              placeholder="Nombres completos"
              value={formData.nombre}
              onChange={handleChange}
              disabled={submitting}
              style={inputStyle}
              required
            />
          </div>

          <div>
            <label style={labelStyle}>Apellidos <span style={{ color: '#ef4444' }}>*</span></label>
            <input
              type="text"
              name="apellido"
              placeholder="Apellidos completos"
              value={formData.apellido}
              onChange={handleChange}
              disabled={submitting}
              style={inputStyle}
              required
            />
          </div>
        </div>

        {/* 2. CARRERA DE ORIGEN Y CARRERA DE TUTORÍA */}
        <h3 style={{ fontSize: '15px', fontWeight: '700', color: darkMode ? '#38bdf8' : '#0284c7', marginBottom: '16px', borderBottom: `1px solid ${darkMode ? '#253652' : '#f1f5f9'}`, paddingBottom: '8px' }}>
          Asignación de Tutoría Especial (Periodo {periodoActivo})
        </h3>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '16px', marginBottom: '18px' }}>
          <div>
            <label style={labelStyle}>Carrera del alumno (origen) <span style={{ color: '#ef4444' }}>*</span></label>
            <select
              name="carreraReal"
              value={formData.carreraReal}
              onChange={handleChange}
              disabled={submitting || cargandoCatalogo}
              style={inputStyle}
              required
            >
              <option value="">-- Seleccionar Carrera de Origen --</option>
              {carreras.map(c => (
                <option key={c.id || c.nombre} value={c.nombre}>{c.nombre}</option>
              ))}
            </select>
          </div>

          <div>
            <label style={labelStyle}>Carrera donde hará la tutoría <span style={{ color: '#ef4444' }}>*</span></label>
            <select
              name="carreraTutoria"
              value={formData.carreraTutoria}
              onChange={handleChange}
              disabled={submitting || cargandoCatalogo}
              style={inputStyle}
              required
            >
              <option value="">-- Seleccionar Carrera para Tutorías --</option>
              {carreras.map(c => (
                <option key={c.id || c.nombre} value={c.nombre}>{c.nombre}</option>
              ))}
            </select>
          </div>
        </div>

        {/* 3. SELECTOR CICLO x SECCIÓN */}
        <SelectorClaseTutoria
          carreras={carreras}
          carreraTutoria={formData.carreraTutoria}
          asignacionesPeriodo={asignacionesPeriodo}
          periodoActivo={periodoActivo}
          claseSeleccionada={claseSeleccionada}
          onSeleccionar={setClaseSeleccionada}
          darkMode={darkMode}
        />

        {/* 4. RESUMEN ANTES DE GUARDAR */}
        {claseSeleccionada && (
          <div style={{
            padding: '12px 14px',
            borderRadius: '8px',
            backgroundColor: darkMode ? '#064e3b' : '#ecfdf5',
            border: '1px solid #10b981',
            color: darkMode ? '#d1fae5' : '#065f46',
            fontSize: '13px',
            fontWeight: '600',
            marginBottom: '20px'
          }}>
            El alumno <strong>{formData.nombre || '...'} {formData.apellido || ''}</strong> ({formData.carreraReal || 'sin carrera origen'}) hará tutoría en{' '}
            <strong>{formData.carreraTutoria} - Ciclo {claseSeleccionada.ciclo} - Sección {claseSeleccionada.seccion}</strong> con el tutor{' '}
            <strong>{claseSeleccionada.tutorNombre}</strong> (periodo {periodoActivo}).
          </div>
        )}

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px', paddingTop: '12px', borderTop: `1px solid ${darkMode ? '#253652' : '#f1f5f9'}` }}>
          <button
            type="button"
            onClick={() => navigate('/admin/entrevistas')}
            disabled={submitting}
            style={{
              padding: '10px 20px',
              borderRadius: '8px',
              border: `1px solid ${darkMode ? '#334155' : '#cbd5e1'}`,
              backgroundColor: 'transparent',
              color: darkMode ? '#cbd5e1' : '#475569',
              fontWeight: '600',
              cursor: 'pointer'
            }}
          >
            Cancelar
          </button>

          <button
            type="submit"
            disabled={submitting || !claseSeleccionada}
            style={{
              padding: '10px 24px',
              borderRadius: '8px',
              border: 'none',
              backgroundColor: !claseSeleccionada ? '#94a3b8' : '#0284c7',
              color: '#ffffff',
              fontWeight: '700',
              cursor: submitting || !claseSeleccionada ? 'not-allowed' : 'pointer',
              boxShadow: claseSeleccionada ? '0 2px 6px rgba(2, 132, 199, 0.3)' : 'none',
              opacity: submitting ? 0.7 : 1
            }}
          >
            {submitting ? 'Registrando...' : 'Registrar Alumno Especial'}
          </button>
        </div>
      </form>
    </div>
  );
}
