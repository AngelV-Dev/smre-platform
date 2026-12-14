import { useState, useEffect } from 'react';
import api from '../../api/axiosInstance';
import { useDarkMode } from '../../context/DarkModeContext';

export default function ReportesAdmin() {
  const { darkMode } = useDarkMode();

  const [periodos, setPeriodos] = useState([]);
  const [periodoSeleccionado, setPeriodoSeleccionado] = useState('');
  const [incluirDetalle, setIncluirDetalle] = useState(false);
  const [preview, setPreview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [descargando, setDescargando] = useState(false);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');

  const [modalLogs, setModalLogs] = useState({ abierto: false, logs: [], loading: false, error: '' });

  useEffect(() => {
    const init = async () => {
      try {
        setLoading(true);
        const [resActivo, resPeriodos] = await Promise.allSettled([
          api.get('/api/v1/periodo-activo'),
          api.get('/api/v1/admin/reportes/periodos')
        ]);
        const pActivo = resActivo.status === 'fulfilled'
          ? (resActivo.value.data?.data?.periodo || resActivo.value.data?.periodo || '2026-II')
          : '2026-II';
        const lista = resPeriodos.status === 'fulfilled'
          ? (resPeriodos.value.data?.data || [])
          : [];
        const combinados = Array.from(new Set([pActivo, ...lista].filter(Boolean)));
        setPeriodos(combinados);
        setPeriodoSeleccionado(pActivo);
        if (resPeriodos.status === 'rejected') {
          setError('No se pudo cargar la lista completa de periodos; mostrando el periodo activo.');
        }
      } catch (err) {
        setPeriodos(['2026-II']);
        setPeriodoSeleccionado('2026-II');
        setError(err.response?.data?.message || 'No se pudieron cargar los periodos.');
      } finally {
        setLoading(false);
      }
    };
    init();
  }, []);

  useEffect(() => {
    if (!periodoSeleccionado) return;
    const cargarVistaPrevia = async () => {
      try {
        setLoading(true);
        setError('');
        setMensaje('');
        const res = await api.get(`/api/v1/admin/reportes/general/preview?periodo=${encodeURIComponent(periodoSeleccionado)}`);
        setPreview(res.data?.data || null);
      } catch (err) {
        setPreview(null);
        setError(err.response?.data?.message || 'Error al cargar la vista previa del reporte.');
      } finally {
        setLoading(false);
      }
    };
    cargarVistaPrevia();
  }, [periodoSeleccionado]);

  const handleDescargarExcel = async () => {
    if (!periodoSeleccionado || preview?.sinDatos) return;
    try {
      setDescargando(true);
      setError('');
      setMensaje('');
      const res = await api.get(
        `/api/v1/admin/reportes/general/excel?periodo=${encodeURIComponent(periodoSeleccionado)}&incluirDetalle=${incluirDetalle}`,
        { responseType: 'blob' }
      );
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `reporte_general_${periodoSeleccionado}.xlsx`);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
      setMensaje(`Reporte general del periodo ${periodoSeleccionado} descargado correctamente.`);
    } catch (err) {
      setError(err.response?.data?.message || 'No se pudo descargar el reporte Excel.');
    } finally {
      setDescargando(false);
    }
  };

  const abrirHistorialDescargas = async () => {
    setModalLogs({ abierto: true, logs: [], loading: true, error: '' });
    try {
      const res = await api.get('/api/v1/admin/reportes/log');
      setModalLogs({ abierto: true, logs: res.data?.data || [], loading: false, error: '' });
    } catch (err) {
      setModalLogs({
        abierto: true,
        logs: [],
        loading: false,
        error: err.response?.data?.message || 'Error al cargar el historial de descargas.'
      });
    }
  };

  const cardStyle = {
    backgroundColor: darkMode ? '#18233c' : '#ffffff',
    border: `1px solid ${darkMode ? '#253652' : '#e2e8f0'}`,
    borderRadius: '12px',
    padding: '16px'
  };

  const statTitleStyle = {
    fontSize: '11px',
    fontWeight: '700',
    textTransform: 'uppercase',
    color: darkMode ? '#94a3b8' : '#64748b',
    marginBottom: '6px'
  };

  const statValStyle = {
    fontSize: '24px',
    fontWeight: '800',
    color: darkMode ? '#ffffff' : '#0f172a'
  };

  const formatPct = (ratio) => `${((ratio || 0) * 100).toFixed(1)}%`;

  return (
    <div style={{ maxWidth: '1120px', margin: '0 auto', padding: '16px' }}>
      <div className="smre-title-container" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px', marginBottom: '20px' }}>
        <div>
          <h1 style={{ fontSize: '24px', fontWeight: '800', color: darkMode ? '#ffffff' : '#0f172a', margin: '0 0 4px 0' }}>
            Reportes Generales
          </h1>
          <p style={{ color: darkMode ? '#94a3b8' : '#64748b', fontSize: '14px', margin: 0 }}>
            Genera y descarga el consolidado institucional en Excel por periodo académico.
          </p>
        </div>
        <button
          onClick={abrirHistorialDescargas}
          className="smre-btn-primary"
          style={{ backgroundColor: '#475569' }}
        >
          📋 Historial de Descargas
        </button>
      </div>

      {/* Controles */}
      <div style={{ ...cardStyle, marginBottom: '20px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
        <div style={{ display: 'flex', alignItems: 'flex-end', justifyContent: 'space-between', flexWrap: 'wrap', gap: '16px' }}>
          <div style={{ minWidth: '240px' }}>
            <label style={{ display: 'block', fontSize: '13px', fontWeight: '700', color: darkMode ? '#cbd5e1' : '#334155', marginBottom: '6px' }}>
              Periodo académico
            </label>
            <select
              value={periodoSeleccionado}
              onChange={(e) => setPeriodoSeleccionado(e.target.value)}
              className="smre-select"
              style={{ minWidth: '220px' }}
            >
              {periodos.map(p => (
                <option key={p} value={p}>{p}</option>
              ))}
            </select>
          </div>

          <button
            onClick={handleDescargarExcel}
            disabled={loading || descargando || !preview || preview.sinDatos}
            className="smre-btn-primary"
            style={{
              backgroundColor: (!preview || preview.sinDatos) ? '#9ca3af' : '#15803d',
              cursor: (!preview || preview.sinDatos) ? 'not-allowed' : 'pointer',
              padding: '10px 20px',
              fontSize: '14px',
              fontWeight: '700'
            }}
          >
            {descargando ? 'Generando Excel...' : '📊 Descargar Reporte General (.xlsx)'}
          </button>
        </div>

        <label style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: 'pointer', fontSize: '13px', color: darkMode ? '#e2e8f0' : '#334155' }}>
          <input
            type="checkbox"
            autoComplete="off"
            checked={incluirDetalle}
            onChange={(e) => setIncluirDetalle(e.target.checked)}
          />
          <span>Incluir detalle de entrevistas (contiene observaciones confidenciales)</span>
        </label>
      </div>

      {mensaje && <div className="smre-alert-success" style={{ marginBottom: '16px' }}>{mensaje}</div>}
      {error && <div className="smre-alert-danger" style={{ marginBottom: '16px' }}>{error}</div>}

      {loading ? (
        <p style={{ color: darkMode ? '#94a3b8' : '#64748b' }}>Cargando vista previa...</p>
      ) : preview?.sinDatos ? (
        <div style={{
          ...cardStyle,
          backgroundColor: darkMode ? '#1e293b' : '#f8fafc',
          textAlign: 'center',
          padding: '40px 20px',
          color: darkMode ? '#cbd5e1' : '#475569'
        }}>
          <h3 style={{ margin: '0 0 6px 0', fontSize: '18px' }}>No hay datos para este periodo</h3>
          <p style={{ margin: 0, fontSize: '14px' }}>
            El periodo <strong>{preview.periodo}</strong> no registra alumnos ni entrevistas, por lo que no se puede descargar un Excel vacío.
          </p>
        </div>
      ) : preview && (
        <>
          {/* Advertencias amarillas de calidad de datos */}
          {preview.advertencias && preview.advertencias.length > 0 && (
            <div style={{
              backgroundColor: '#fffbeb',
              border: '1px solid #f59e0b',
              borderRadius: '10px',
              padding: '14px 16px',
              marginBottom: '20px',
              color: '#92400e',
              fontSize: '13px'
            }}>
              <strong style={{ display: 'block', marginBottom: '6px' }}>⚠️ Observaciones en los datos del periodo {preview.periodo}:</strong>
              <ul style={{ margin: 0, paddingLeft: '20px' }}>
                {preview.advertencias.map((adv, idx) => (
                  <li key={idx}>{adv}</li>
                ))}
              </ul>
            </div>
          )}

          {/* Tarjetas resumen */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: '14px', marginBottom: '24px' }}>
            <div style={cardStyle}>
              <div style={statTitleStyle}>Total Alumnos</div>
              <div style={statValStyle}>{preview.totalAlumnos}</div>
            </div>
            <div style={cardStyle}>
              <div style={statTitleStyle}>Entrevistados</div>
              <div style={statValStyle}>{preview.alumnosEntrevistados}</div>
            </div>
            <div style={cardStyle}>
              <div style={statTitleStyle}>% Cobertura</div>
              <div style={{ ...statValStyle, color: '#0284c7' }}>{formatPct(preview.porcentajeCobertura)}</div>
            </div>
            <div style={cardStyle}>
              <div style={statTitleStyle}>Riesgo Alto / Medio / Bajo</div>
              <div style={{ fontSize: '18px', fontWeight: '800', color: darkMode ? '#ffffff' : '#0f172a' }}>
                <span style={{ color: '#dc2626' }}>{preview.riesgoAlto}</span> /{' '}
                <span style={{ color: '#d97706' }}>{preview.riesgoMedio}</span> /{' '}
                <span style={{ color: '#16a34a' }}>{preview.riesgoBajo}</span>
              </div>
              <div style={{ fontSize: '11px', color: darkMode ? '#94a3b8' : '#64748b', marginTop: '4px' }}>
                Sin evaluar: {preview.sinEvaluar}
              </div>
            </div>
            <div style={cardStyle}>
              <div style={statTitleStyle}>Tutores Habilitados</div>
              <div style={statValStyle}>{preview.totalTutoresHabilitados}</div>
            </div>
            <div style={cardStyle}>
              <div style={statTitleStyle}>Alumnos Especiales</div>
              <div style={statValStyle}>{preview.totalAlumnosEspeciales}</div>
              {preview.alumnosEspecialesSinTutor > 0 && (
                <div style={{ fontSize: '11px', color: '#dc2626', fontWeight: '700', marginTop: '4px' }}>
                  Sin tutor: {preview.alumnosEspecialesSinTutor}
                </div>
              )}
            </div>
          </div>

          {/* Vista previa Por Carrera */}
          <div style={{ ...cardStyle, marginBottom: '20px', overflowX: 'auto' }}>
            <h2 style={{ fontSize: '16px', fontWeight: '700', margin: '0 0 12px 0', color: darkMode ? '#ffffff' : '#0f172a' }}>
              Vista previa — Por carrera
            </h2>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Carrera</th>
                  <th>Clases con tutor</th>
                  <th>Alumnos</th>
                  <th>Entrevistados</th>
                  <th>% Cobertura</th>
                  <th>Alto</th>
                  <th>Medio</th>
                  <th>Bajo</th>
                  <th>Sin evaluar</th>
                </tr>
              </thead>
              <tbody>
                {(preview.porCarrera || []).map((c, idx) => (
                  <tr key={idx}>
                    <td>{c.carrera}</td>
                    <td>{c.clasesConTutor}</td>
                    <td>{c.alumnos}</td>
                    <td>{c.entrevistados}</td>
                    <td>{formatPct(c.porcentajeCobertura)}</td>
                    <td>{c.riesgoAlto}</td>
                    <td>{c.riesgoMedio}</td>
                    <td>{c.riesgoBajo}</td>
                    <td>{c.sinEvaluar}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Vista previa Por Tutor */}
          <div style={{ ...cardStyle, overflowX: 'auto' }}>
            <h2 style={{ fontSize: '16px', fontWeight: '700', margin: '0 0 12px 0', color: darkMode ? '#ffffff' : '#0f172a' }}>
              Vista previa — Por tutor
            </h2>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Tutor</th>
                  <th>Estado en periodo</th>
                  <th>Alumnos</th>
                  <th>Entrevistados</th>
                  <th>Entrevistas</th>
                  <th>% Cobertura</th>
                  <th>Alto</th>
                  <th>Medio</th>
                  <th>Bajo</th>
                </tr>
              </thead>
              <tbody>
                {(preview.porTutor || []).map((t, idx) => (
                  <tr key={idx}>
                    <td>{t.tutorNombre}</td>
                    <td>{t.estadoPeriodo}</td>
                    <td>{t.alumnosAsignados}</td>
                    <td>{t.entrevistados}</td>
                    <td>{t.entrevistasRealizadas}</td>
                    <td>{formatPct(t.porcentajeCobertura)}</td>
                    <td>{t.riesgoAlto}</td>
                    <td>{t.riesgoMedio}</td>
                    <td>{t.riesgoBajo}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {/* MODAL HISTORIAL DE DESCARGAS */}
      {modalLogs.abierto && (
        <div style={{
          position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
          backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex',
          alignItems: 'center', justifyContent: 'center', zIndex: 1000
        }}>
          <div className="smre-card" style={{ maxWidth: '760px', width: '95%', maxHeight: '85vh', overflowY: 'auto' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
              <h2 style={{ fontSize: '18px', fontWeight: 'bold', margin: 0 }}>Historial de Descargas de Reportes</h2>
              <button
                onClick={() => setModalLogs({ abierto: false, logs: [], loading: false, error: '' })}
                style={{ background: 'none', border: 'none', fontSize: '20px', cursor: 'pointer' }}
              >
                ✕
              </button>
            </div>
            {modalLogs.loading ? (
              <p>Cargando...</p>
            ) : modalLogs.error ? (
              <p className="smre-alert-danger">{modalLogs.error}</p>
            ) : modalLogs.logs.length === 0 ? (
              <p style={{ color: '#64748b' }}>No hay descargas registradas aún.</p>
            ) : (
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Usuario</th>
                    <th>Periodo</th>
                    <th>Incluyó detalle</th>
                  </tr>
                </thead>
                <tbody>
                  {modalLogs.logs.map((l, idx) => (
                    <tr key={l.id || idx}>
                      <td>{l.fecha ? new Date(l.fecha).toLocaleString() : '-'}</td>
                      <td>{l.usuarioEmail}</td>
                      <td>{l.periodo}</td>
                      <td>{l.incluirDetalle ? 'Sí (Confidencial)' : 'No'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
