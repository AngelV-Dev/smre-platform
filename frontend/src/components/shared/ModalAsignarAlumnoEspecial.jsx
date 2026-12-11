import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";
import { useDarkMode } from "../../context/DarkModeContext";

export default function ModalAsignarAlumnoEspecial({ isOpen, onClose, alumno, onAsignado }) {
  const { darkMode } = useDarkMode();

  const [carreras, setCarreras] = useState([]);
  const [carreraReal, setCarreraReal] = useState("");
  const [carreraTutoria, setCarreraTutoria] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!isOpen) return;
    setError("");

    // Cargar catálogo de carreras
    api.get("/api/v1/carreras")
      .then((res) => {
        const list = res.data.data || [];
        setCarreras(list);
      })
      .catch(() => setCarreras([]));

    if (alumno) {
      setCarreraReal(alumno.carreraReal || alumno.carrera || "");
      setCarreraTutoria(alumno.carreraTutoria || "");
    }
  }, [isOpen, alumno]);

  if (!isOpen || !alumno) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (!carreraReal || !carreraReal.trim()) {
      setError("Debe seleccionar la carrera a la que pertenece el alumno.");
      return;
    }
    if (!carreraTutoria || !carreraTutoria.trim()) {
      setError("Debe seleccionar la carrera con la que el alumno hará las tutorías.");
      return;
    }

    try {
      setGuardando(true);
      const res = await api.post(`/api/v1/students/${alumno.id}/asignar-especial`, {
        carreraReal: carreraReal.trim(),
        carreraTutoria: carreraTutoria.trim()
      });

      if (onAsignado) {
        onAsignado(res.data.data || res.data);
      }
      onClose();
    } catch (err) {
      console.error(err);
      setError(err.response?.data?.message || "Error al asignar como Alumno Especial.");
    } finally {
      setGuardando(false);
    }
  };

  const modalBg = darkMode ? "#18233c" : "#ffffff";
  const textColor = darkMode ? "#ffffff" : "#0f172a";
  const subtextColor = darkMode ? "#94a3b8" : "#64748b";
  const borderColor = darkMode ? "#253652" : "#e2e8f0";
  const inputBg = darkMode ? "#0f172a" : "#f8fafc";

  const labelStyle = {
    display: "block",
    fontSize: "13px",
    fontWeight: "700",
    color: darkMode ? "#cbd5e1" : "#334155",
    marginBottom: "6px"
  };

  const selectStyle = {
    width: "100%",
    padding: "10px 14px",
    borderRadius: "8px",
    border: `1px solid ${borderColor}`,
    backgroundColor: inputBg,
    color: textColor,
    fontSize: "14px",
    boxSizing: "border-box"
  };

  return (
    <div style={{
      position: "fixed",
      top: 0,
      left: 0,
      width: "100vw",
      height: "100vh",
      backgroundColor: "rgba(0,0,0,0.65)",
      backdropFilter: "blur(4px)",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      zIndex: 9999,
      padding: "16px"
    }}>
      <div style={{
        backgroundColor: modalBg,
        borderRadius: "16px",
        width: "100%",
        maxWidth: "540px",
        boxShadow: "0 20px 40px rgba(0,0,0,0.35)",
        border: `1px solid ${borderColor}`,
        overflow: "hidden"
      }}>
        {/* Cabecera */}
        <div style={{
          padding: "20px 24px",
          borderBottom: `1px solid ${borderColor}`,
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center"
        }}>
          <div>
            <h2 style={{ margin: 0, fontSize: "18px", fontWeight: "800", color: textColor }}>
              Asignar como Alumno Especial
            </h2>
            <p style={{ margin: "4px 0 0 0", fontSize: "13px", color: subtextColor }}>
              Convierte al alumno suspendido en Alumno Especial y lo reactiva a ACTIVO
            </p>
          </div>
          <button
            onClick={onClose}
            disabled={guardando}
            style={{
              background: "transparent",
              border: "none",
              color: subtextColor,
              fontSize: "22px",
              cursor: "pointer",
              lineHeight: 1
            }}
          >
            ×
          </button>
        </div>

        {/* Resumen datos del alumno */}
        <div style={{ padding: "20px 24px" }}>
          <div style={{
            padding: "14px 16px",
            backgroundColor: darkMode ? "#0f172a" : "#f1f5f9",
            borderRadius: "10px",
            marginBottom: "20px",
            border: `1px solid ${borderColor}`,
            fontSize: "13px"
          }}>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px" }}>
              <div>
                <span style={{ color: subtextColor, fontWeight: "600" }}>Alumno: </span>
                <strong style={{ color: textColor }}>{alumno.nombre} {alumno.apellido}</strong>
              </div>
              <div>
                <span style={{ color: subtextColor, fontWeight: "600" }}>Código: </span>
                <strong style={{ color: textColor }}>{alumno.codigo}</strong>
              </div>
              <div>
                <span style={{ color: subtextColor, fontWeight: "600" }}>Ciclo: </span>
                <strong style={{ color: textColor }}>{alumno.semestre || "—"}</strong>
              </div>
              <div>
                <span style={{ color: subtextColor, fontWeight: "600" }}>Grupo: </span>
                <strong style={{ color: textColor }}>{alumno.grupo || "—"}</strong>
              </div>
            </div>
          </div>

          {error && (
            <div style={{
              padding: "10px 14px",
              borderRadius: "8px",
              backgroundColor: "#fef2f2",
              color: "#dc2626",
              border: "1px solid #fecaca",
              fontSize: "13px",
              marginBottom: "16px"
            }}>
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit}>
            {/* 1. Carrera a la que pertenece */}
            <div style={{ marginBottom: "18px" }}>
              <label style={labelStyle}>
                Carrera a la que pertenece <span style={{ color: "#ef4444" }}>*</span>
              </label>
              <select
                value={carreraReal}
                onChange={(e) => setCarreraReal(e.target.value)}
                disabled={guardando}
                style={selectStyle}
                required
              >
                <option value="">-- Seleccionar Carrera de Origen --</option>
                {carreras.map((c) => (
                  <option key={c.id || c.nombre} value={c.nombre}>
                    {c.nombre}
                  </option>
                ))}
                {/* Fallback si la carrera original no está en la lista */}
                {carreraReal && !carreras.some(c => c.nombre === carreraReal) && (
                  <option value={carreraReal}>{carreraReal}</option>
                )}
              </select>
              <span style={{ fontSize: "11px", color: subtextColor, marginTop: "4px", display: "block" }}>
                Carrera académica real a la que pertenece el alumno.
              </span>
            </div>

            {/* 2. Carrera con la que hará las tutorías */}
            <div style={{ marginBottom: "24px" }}>
              <label style={labelStyle}>
                Carrera con la que hará las tutorías <span style={{ color: "#ef4444" }}>*</span>
              </label>
              <select
                value={carreraTutoria}
                onChange={(e) => setCarreraTutoria(e.target.value)}
                disabled={guardando}
                style={selectStyle}
                required
              >
                <option value="">-- Seleccionar Carrera para Tutorías --</option>
                {carreras.map((c) => (
                  <option key={c.id || c.nombre} value={c.nombre}>
                    {c.nombre}
                  </option>
                ))}
              </select>
              <span style={{ fontSize: "11px", color: subtextColor, marginTop: "4px", display: "block" }}>
                El alumno será asignado a los tutores de esta carrera para sus sesiones de tutoría.
              </span>
            </div>

            {/* Botones de acción */}
            <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
              <button
                type="button"
                onClick={onClose}
                disabled={guardando}
                style={{
                  padding: "9px 18px",
                  borderRadius: "8px",
                  border: `1px solid ${borderColor}`,
                  backgroundColor: "transparent",
                  color: subtextColor,
                  fontSize: "13px",
                  fontWeight: "600",
                  cursor: "pointer"
                }}
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={guardando}
                style={{
                  padding: "9px 20px",
                  borderRadius: "8px",
                  border: "none",
                  backgroundColor: "#d97706",
                  color: "#ffffff",
                  fontSize: "13px",
                  fontWeight: "700",
                  cursor: guardando ? "not-allowed" : "pointer",
                  boxShadow: "0 2px 6px rgba(217, 119, 6, 0.3)"
                }}
              >
                {guardando ? "Asignando..." : "Asignar como Alumno Especial"}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
