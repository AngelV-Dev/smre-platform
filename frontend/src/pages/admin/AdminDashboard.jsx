import { useState, useEffect } from 'react';
import '../../components/layout/Layout.css';
import AsignacionTutorModal from '../../components/shared/AsignacionTutorModal';
import GraficosDashboard from '../../components/shared/GraficosDashboard';
import api from '../../api/axiosInstance';
import { normalizarPeriodo, sonPeriodosEquivalentes } from '../../utils/periodoHelper';

const AdminDashboard = () => {
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [asignaciones, setAsignaciones] = useState([]);
  const [periodo, setPeriodo] = useState('2026-II');
  const [inputPeriodo, setInputPeriodo] = useState('2026-II');
  const [guardandoPeriodo, setGuardandoPeriodo] = useState(false);
  const [mensajePeriodo, setMensajePeriodo] = useState('');

  // 1. Cargar el periodo activo persistente del sistema
  const cargarPeriodoActivo = async () => {
    try {
      const res = await api.get('/api/v1/periodo-activo');
      const data = res.data?.data || res.data;
      if (data?.periodo) {
        setPeriodo(data.periodo);
        setInputPeriodo(data.periodo);
      }
    } catch (err) {
      console.error('Error al cargar periodo activo del sistema:', err);
    }
  };

  useEffect(() => {
    cargarPeriodoActivo();
  }, []);

  // 2. Cargar asignaciones del periodo seleccionado
  const cargarAsignaciones = async () => {
    try {
      const res = await api.get(`/api/v1/admin/asignaciones?periodo=${periodo}`);
      setAsignaciones(res.data || []);
    } catch (err) {
      console.error('Error cargando asignaciones:', err);
    }
  };

  useEffect(() => {
    if (periodo) {
      cargarAsignaciones();
    }
  }, [periodo]);

  // 3. Cambiar y persistir el periodo activo del sistema (solo ADMIN y ADMIN_TUTOR)
  const handleGuardarPeriodoActivo = async () => {
    const norm = normalizarPeriodo(inputPeriodo) || inputPeriodo.trim().toUpperCase();
    if (!norm) return;

    try {
      setGuardandoPeriodo(true);
      setMensajePeriodo('');
      const res = await api.put('/api/v1/periodo-activo', { periodo: norm });
      const periodoGuardado = res.data?.data?.periodo || norm;
      setPeriodo(periodoGuardado);
      setInputPeriodo(periodoGuardado);
      setMensajePeriodo(`✅ Periodo activo del sistema guardado: ${periodoGuardado}`);
      setTimeout(() => setMensajePeriodo(''), 4000);
    } catch (err) {
      console.error('Error al actualizar periodo activo:', err);
      alert(err.response?.data?.message || 'Error al actualizar el periodo activo');
    } finally {
      setGuardandoPeriodo(false);
    }
  };

  const headers = ['N°', 'Especialidad', 'Ciclo', 'Tutor', 'Grupo', 'Secciones'];

  return (
    <div className="dashboard-container">

      {/* Tabla de Tutores */}
      <div className="dashboard-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
        <div>
          <h2>Asignación de Tutores</h2>
          <p style={{ margin: 0, fontSize: '13px', color: 'var(--color-text-light, #64748b)' }}>
            Gestiona los tutores y grupos del periodo académico activo.
          </p>
        </div>

        <div className="filter-bar" style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
          <label style={{ fontSize: '12px', fontWeight: '700', color: '#475569' }}>
            Periodo Activo:
          </label>
          <input
            type="text"
            className="filter-input"
            placeholder="Ej: 2026-II"
            value={inputPeriodo}
            onChange={(e) => setInputPeriodo(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter') handleGuardarPeriodoActivo(); }}
            style={{ width: '120px', padding: '6px 10px', fontSize: '13px', fontWeight: '700' }}
          />
          <button
            type="button"
            onClick={handleGuardarPeriodoActivo}
            disabled={guardandoPeriodo || sonPeriodosEquivalentes(inputPeriodo, periodo)}
            style={{
              padding: '6px 14px',
              borderRadius: '6px',
              border: 'none',
              backgroundColor: !sonPeriodosEquivalentes(inputPeriodo, periodo) ? '#0284c7' : '#94a3b8',
              color: '#ffffff',
              fontSize: '12px',
              fontWeight: '700',
              cursor: !sonPeriodosEquivalentes(inputPeriodo, periodo) ? 'pointer' : 'default',
              transition: 'background-color 0.2s'
            }}
          >
            {guardandoPeriodo ? 'Guardando...' : 'Fijar Periodo'}
          </button>
          <button
            className="add-button"
            title="Nueva Asignación"
            onClick={() => setIsModalOpen(true)}
          >
            +
          </button>
        </div>
      </div>

      {mensajePeriodo && (
        <div style={{
          backgroundColor: '#ecfdf5',
          border: '1px solid #a7f3d0',
          color: '#065f46',
          borderRadius: '8px',
          padding: '8px 14px',
          fontSize: '13px',
          fontWeight: '600',
          marginBottom: '16px'
        }}>
          {mensajePeriodo}
        </div>
      )}

      <table className="data-table">
        <thead>
          <tr>
            {headers.map((h, i) => <th key={i}>{h}</th>)}
          </tr>
        </thead>
        <tbody>
          {asignaciones.length === 0 ? (
            <tr>
              <td colSpan={6} style={{ textAlign: 'center', color: 'var(--color-text-light)', padding: '20px' }}>
                No hay asignaciones para el período {periodo}
              </td>
            </tr>
          ) : (
            asignaciones.map((a, i) => (
              <tr key={a.id}>
                <td>{i + 1}</td>
                <td>{a.especialidad}</td>
                <td>{a.ciclo}</td>
                <td>{a.tutorNombre}</td>
                <td>{a.grupo}</td>
                <td>{a.secciones}</td>
              </tr>
            ))
          )}
        </tbody>
      </table>

      {/* Gráficos */}
      <GraficosDashboard periodo={periodo} />

      <AsignacionTutorModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSaved={cargarAsignaciones}
        periodoDefault={periodo}
      />

    </div>
  );
};

export default AdminDashboard;