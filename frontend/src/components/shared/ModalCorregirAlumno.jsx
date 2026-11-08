import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";
import { useDarkMode } from "../../context/DarkModeContext";

export default function ModalCorregirAlumno({ isOpen, onClose, alumnoInicial, onAlumnoActualizado }) {
  const { darkMode } = useDarkMode();

  const [alumnoSeleccionado, setAlumnoSeleccionado] = useState(alumnoInicial || null);
  const [busqueda, setBusqueda] = useState("");
  const [buscando, setBuscando] = useState(false);
  const [errorBusqueda, setErrorBusqueda] = useState("");

  const [form, setForm] = useState({
    nombre: "",
    apellido: "",
    carrera: "",
    semestre: "",
    grupo: "",
    edad: "",
  });

  const [carreras, setCarreras] = useState([]);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje] = useState("");
  const [error, setError] = useState("");

  const [auditoria, setAuditoria] = useState([]);
  const [historialCarreras, setHistorialCarreras] = useState([]);
  const [cargandoHistorial, setCargandoHistorial] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    // Cargar carreras
    api.get("/api/v1/carreras")
      .then((res) => setCarreras(res.data.data || []))
      .catch(() => setCarreras([]));

    if (alumnoInicial) {
      cargarDatosAlumno(alumnoInicial);
    } else {
      setAlumnoSeleccionado(null);
      setBusqueda("");
      setForm({ nombre: "", apellido: "", carrera: "", semestre: "", grupo: "", edad: "" });
      setAuditoria([]);
      setHistorialCarreras([]);
      setMensaje("");
      setError("");
    }
  }, [isOpen, alumnoInicial]);

  const cargarDatosAlumno = (al) => {
    setAlumnoSeleccionado(al);
    setForm({
      nombre: al.nombre || "",
      apellido: al.apellido || "",
      carrera: al.carrera || "",
      semestre: al.semestre || "",
      grupo: al.grupo || "",
      edad: al.edad || "",
    });
    setMensaje("");
    setError("");

    // Cargar auditoría y carreras
    setCargandoHistorial(true);
    Promise.all([
      api.get(`/api/v1/students/${al.id}/auditoria`).catch(() => ({ data: { data: [] } })),
      api.get(`/api/v1/students/${al.id}/historial-carreras`).catch(() => ({ data: { data: [] } })),
    ])
      .then(([resAud, resCar]) => {
        setAuditoria(resAud.data.data || []);
        setHistorialCarreras(resCar.data.data || []);
      })
      .finally(() => setCargandoHistorial(false));
  };

  const handleBuscarAlumno = async (e) => {
    e.preventDefault();
    if (!busqueda.trim()) return;
    setBuscando(true);
    setErrorBusqueda("");
    try {
      const res = await api.get(`/api/v1/students/codigo/${busqueda.trim()}`);
      if (res.data.data) {
        cargarDatosAlumno(res.data.data);
      } else {
        setErrorBusqueda("No se encontró ningún alumno con ese código.");
      }
    } catch {
      setErrorBusqueda("No se encontró ningún alumno con ese código.");
    } finally {
      setBuscando(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!alumnoSeleccionado) return;
    setGuardando(true);
    setError("");
    setMensaje("");

    try {
      const payload = {
        nombre: form.nombre.trim(),
        apellido: form.apellido.trim(),
        carrera: form.carrera.trim(),
        semestre: form.semestre.trim(),
        grupo: form.grupo.trim(),
        edad: form.edad ? parseInt(form.edad, 10) : null,
      };

      const res = await api.put(`/api/v1/students/${alumnoSeleccionado.id}/corregir`, payload);
      const alumnoActualizado = res.data.data;
      setMensaje("¡Datos corregidos correctamente! Los cambios han quedado registrados en la auditoría.");

      if (onAlumnoActualizado) {
        onAlumnoActualizado(alumnoActualizado);
      }

      // Recargar auditoría e historial
      cargarDatosAlumno(alumnoActualizado);
    } catch (err) {
      setError(err.response?.data?.message || "Error al guardar corrección.");
    } finally {
      setGuardando(false);
    }
  };

  if (!isOpen) return null;

  const bgModal = darkMode ? "#18233c" : "#ffffff";
  const borderModal = darkMode ? "#253652" : "#e2e8f0";
  const textTitle = darkMode ? "#ffffff" : "#0f172a";
  const textSub = darkMode ? "#94a3b8" : "#64748b";
  const inputBg = darkMode ? "#0f172a" : "#f8fafc";
  const inputBorder = darkMode ? "#334155" : "#cbd5e1";
  const textColor = darkMode ? "#f8fafc" : "#0f172a";

  const inputStyle = {
    width: "100%",
    padding: "8px 12px",
    backgroundColor: inputBg,
    border: `1px solid ${inputBorder}`,
    borderRadius: "6px",
    color: textColor,
    fontSize: "13px",
    boxSizing: "border-box",
  };

  const labelStyle = {
    display: "block",
    fontSize: "12px",
    fontWeight: "700",
    color: textColor,
    marginBottom: "4px",
  };

  return (
    <div style={{
      position: "fixed",
      top: 0,
      left: 0,
      right: 0,
      bottom: 0,
      backgroundColor: "rgba(0, 0, 0, 0.6)",
      display: "flex",
      justifyContent: "center",
      alignItems: "center",
      zIndex: 9999,
      padding: "16px",
    }}>
      <div style={{
        backgroundColor: bgModal,
        border: `1px solid ${borderModal}`,
        borderRadius: "12px",
        width: "100%",
        maxWidth: "680px",
        maxHeight: "90vh",
        overflowY: "auto",
        boxShadow: "0 10px 30px rgba(0,0,0,0.3)",
        padding: "24px",
      }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "16px" }}>
          <div>
            <h2 style={{ fontSize: "18px", fontWeight: "800", color: textTitle, margin: "0 0 4px 0" }}>
              ✏️ Corrección Manual de Datos de Alumno
            </h2>
            <p style={{ fontSize: "12px", color: textSub, margin: 0 }}>
              Modifica los datos individuales sin subir un archivo completo. Todo cambio queda registrado con fecha y responsable.
            </p>
          </div>
          <button
            onClick={onClose}
            style={{
              background: "none",
              border: "none",
              fontSize: "20px",
              color: textSub,
              cursor: "pointer",
              padding: "0 4px",
            }}
          >
            ✕
          </button>
        </div>

        {/* Buscador si no hay alumno seleccionado */}
        {!alumnoInicial && (
          <form onSubmit={handleBuscarAlumno} style={{ display: "flex", gap: "8px", marginBottom: "16px" }}>
            <input
              type="text"
              placeholder="Buscar por código de alumno (ej. ALU001 o 2024001)..."
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
              style={inputStyle}
            />
            <button
              type="submit"
              disabled={buscando}
              style={{
                backgroundColor: "var(--color-secondary)",
                color: "white",
                padding: "8px 16px",
                borderRadius: "6px",
                fontSize: "12px",
                fontWeight: "600",
                cursor: buscando ? "not-allowed" : "pointer",
                whiteSpace: "nowrap",
              }}
            >
              {buscando ? "Buscando..." : "Buscar Alumno"}
            </button>
          </form>
        )}

        {errorBusqueda && (
          <div style={{ backgroundColor: "#fef2f2", color: "#b91c1c", border: "1px solid #fecaca", padding: "8px 12px", borderRadius: "6px", fontSize: "12px", marginBottom: "12px" }}>
            {errorBusqueda}
          </div>
        )}

        {mensaje && (
          <div style={{ backgroundColor: "#f0fff4", color: "#166534", border: "1px solid #bbf7d0", padding: "10px 14px", borderRadius: "6px", fontSize: "13px", marginBottom: "16px" }}>
            {mensaje}
          </div>
        )}

        {error && (
          <div style={{ backgroundColor: "#fef2f2", color: "#b91c1c", border: "1px solid #fecaca", padding: "10px 14px", borderRadius: "6px", fontSize: "13px", marginBottom: "16px" }}>
            {error}
          </div>
        )}

        {alumnoSeleccionado ? (
          <form onSubmit={handleSubmit}>
            <div style={{ backgroundColor: darkMode ? "#101827" : "#f1f5f9", padding: "12px", borderRadius: "8px", marginBottom: "16px", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <p style={{ margin: 0, fontWeight: "700", fontSize: "13px", color: textTitle }}>
                  Alumno: {alumnoSeleccionado.nombre} {alumnoSeleccionado.apellido}
                </p>
                <p style={{ margin: 0, fontSize: "12px", color: textSub }}>
                  Código: <strong>{alumnoSeleccionado.codigo}</strong> · Correo: <strong>{alumnoSeleccionado.email}</strong>
                </p>
              </div>
              {!alumnoInicial && (
                <button
                  type="button"
                  onClick={() => setAlumnoSeleccionado(null)}
                  style={{ background: "none", border: "none", color: "var(--color-secondary)", fontSize: "12px", fontWeight: "600", cursor: "pointer" }}
                >
                  Cambiar
                </button>
              )}
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px", marginBottom: "12px" }}>
              <div>
                <label style={labelStyle}>Nombres *</label>
                <input
                  type="text"
                  name="nombre"
                  value={form.nombre}
                  onChange={handleChange}
                  required
                  style={inputStyle}
                />
              </div>
              <div>
                <label style={labelStyle}>Apellidos *</label>
                <input
                  type="text"
                  name="apellido"
                  value={form.apellido}
                  onChange={handleChange}
                  required
                  style={inputStyle}
                />
              </div>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "2fr 1fr 1fr", gap: "12px", marginBottom: "12px" }}>
              <div>
                <label style={labelStyle}>Carrera *</label>
                <select
                  name="carrera"
                  value={form.carrera}
                  onChange={handleChange}
                  required
                  style={inputStyle}
                >
                  <option value="">-- Seleccionar Carrera --</option>
                  {carreras.map((c) => (
                    <option key={c.id || c.nombre} value={c.nombre}>
                      {c.nombre}
                    </option>
                  ))}
                  {form.carrera && !carreras.some(c => c.nombre === form.carrera) && (
                    <option value={form.carrera}>{form.carrera}</option>
                  )}
                </select>
              </div>
              <div>
                <label style={labelStyle}>Ciclo / Semestre *</label>
                <input
                  type="text"
                  name="semestre"
                  placeholder="Ej. Ciclo 2 o 2026-1"
                  value={form.semestre}
                  onChange={handleChange}
                  required
                  style={inputStyle}
                />
              </div>
              <div>
                <label style={labelStyle}>Grupo *</label>
                <input
                  type="text"
                  name="grupo"
                  placeholder="Ej. A, B, Especial"
                  value={form.grupo}
                  onChange={handleChange}
                  required
                  style={inputStyle}
                />
              </div>
            </div>

            <div style={{ display: "flex", gap: "10px", marginTop: "16px", marginBottom: "20px" }}>
              <button
                type="submit"
                disabled={guardando}
                style={{
                  backgroundColor: "#2e7d32",
                  color: "white",
                  padding: "10px 20px",
                  borderRadius: "6px",
                  fontSize: "13px",
                  fontWeight: "600",
                  cursor: guardando ? "not-allowed" : "pointer",
                }}
              >
                {guardando ? "Guardando cambios..." : "Guardar Corrección"}
              </button>
              <button
                type="button"
                onClick={onClose}
                style={{
                  backgroundColor: "transparent",
                  border: `1px solid ${borderModal}`,
                  color: textSub,
                  padding: "10px 16px",
                  borderRadius: "6px",
                  fontSize: "13px",
                  cursor: "pointer",
                }}
              >
                Cerrar
              </button>
            </div>

            {/* SECCIÓN HISTORIAL DE AUDITORÍA Y CARRERAS (Puntos 8 y 12) */}
            <div style={{ borderTop: `1px solid ${borderModal}`, paddingTop: "16px", marginTop: "16px" }}>
              <h4 style={{ fontSize: "13px", fontWeight: "700", color: textTitle, marginBottom: "8px" }}>
                📜 Registro de Auditoría de Cambios
              </h4>
              {cargandoHistorial ? (
                <p style={{ fontSize: "12px", color: textSub }}>Cargando registros...</p>
              ) : auditoria.length === 0 ? (
                <p style={{ fontSize: "12px", color: textSub }}>No hay modificaciones registradas para este alumno.</p>
              ) : (
                <div style={{ maxHeight: "120px", overflowY: "auto", fontSize: "11px", backgroundColor: darkMode ? "#101827" : "#f8fafc", padding: "8px", borderRadius: "6px", border: `1px solid ${borderModal}` }}>
                  {auditoria.map((item) => (
                    <div key={item.id} style={{ marginBottom: "6px", borderBottom: `1px solid ${borderModal}`, paddingBottom: "4px" }}>
                      <span style={{ color: "#2563eb", fontWeight: "700" }}>{item.modificadoPorEmail}</span>
                      <span style={{ color: textSub }}> ({new Date(item.fechaModificacion).toLocaleString()}): </span>
                      <span style={{ color: textColor }}>{item.detalleCambios}</span>
                    </div>
                  ))}
                </div>
              )}

              <h4 style={{ fontSize: "13px", fontWeight: "700", color: textTitle, marginTop: "14px", marginBottom: "8px" }}>
                🎓 Historial de Carreras Cursadas
              </h4>
              {historialCarreras.length === 0 ? (
                <p style={{ fontSize: "12px", color: textSub }}>Sin cambios históricos de carrera registrados.</p>
              ) : (
                <div style={{ fontSize: "11px", backgroundColor: darkMode ? "#101827" : "#f8fafc", padding: "8px", borderRadius: "6px", border: `1px solid ${borderModal}` }}>
                  {historialCarreras.map((c) => (
                    <div key={c.id} style={{ marginBottom: "4px" }}>
                      <strong>{c.carrera}</strong> (Ciclo: {c.ciclo})
                      {c.carreraAnterior && <span style={{ color: textSub }}> · Previa: {c.carreraAnterior}</span>}
                      <span style={{ color: textSub }}> · Registrado: {new Date(c.fechaRegistro).toLocaleDateString()} ({c.motivo || "General"})</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </form>
        ) : (
          <div style={{ textAlign: "center", padding: "32px 0", color: textSub }}>
            <p style={{ fontSize: "2rem", margin: "0 0 8px 0" }}>🔍</p>
            <p style={{ fontSize: "13px", margin: 0 }}>Busca un alumno por su código para iniciar la corrección de datos.</p>
          </div>
        )}
      </div>
    </div>
  );
}
