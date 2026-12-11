import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";
import { useDarkMode } from "../../context/DarkModeContext";
import SelectorClaseTutoria from "./SelectorClaseTutoria";

export default function ModalAsignarAlumnoEspecial({ isOpen, onClose, alumno, onAsignado }) {
  const { darkMode } = useDarkMode();

  const [carreras, setCarreras] = useState([]);
  const [asignacionesPeriodo, setAsignacionesPeriodo] = useState([]);
  const [periodoActivo, setPeriodoActivo] = useState("2026-II");
  const [cargando, setCargando] = useState(false);

  const [carreraReal, setCarreraReal] = useState("");
  const [carreraTutoria, setCarreraTutoria] = useState("");
  const [claseSeleccionada, setClaseSeleccionada] = useState(null);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!isOpen) return;
    setError("");
    setClaseSeleccionada(null);

    const cargarDatos = async () => {
      try {
        setCargando(true);
        const [resCarreras, resPeriodo] = await Promise.all([
          api.get("/api/v1/carreras"),
          api.get("/api/v1/periodo-activo")
        ]);
        const listCarreras = resCarreras.data?.data || [];
        setCarreras(Array.isArray(listCarreras) ? listCarreras : []);

        const pActivo = resPeriodo.data?.data?.periodo || resPeriodo.data?.periodo || "2026-II";
        setPeriodoActivo(pActivo);

        const resAsg = await api.get(`/api/v1/admin/asignaciones?periodo=${encodeURIComponent(pActivo)}`);
        setAsignacionesPeriodo(Array.isArray(resAsg.data) ? resAsg.data : []);
      } catch {
        setCarreras([]);
        setAsignacionesPeriodo([]);
      } finally {
        setCargando(false);
      }
    };

    cargarDatos();

    if (alumno) {
      setCarreraReal(alumno.carreraReal || alumno.carrera || "");
      setCarreraTutoria("");
    }
  }, [isOpen, alumno]);

  if (!isOpen || !alumno) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (!carreraReal || !carreraReal.trim()) {
      setError("Debe seleccionar la carrera de origen del alumno.");
      return;
    }
    if (!carreraTutoria || !carreraTutoria.trim()) {
      setError("Debe seleccionar la carrera donde hará la tutoría.");
      return;
    }
    if (!claseSeleccionada) {
      setError("Debe seleccionar una clase (Ciclo y Sección) con tutor asignado.");
      return;
    }

    try {
      setGuardando(true);
      const res = await api.post(`/api/v1/students/${alumno.id}/asignar-especial`, {
        carreraReal: carreraReal.trim(),
        carreraTutoria: carreraTutoria.trim(),
        ciclo: claseSeleccionada.ciclo,
        seccion: claseSeleccionada.seccion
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
        maxWidth: "700px",
        maxHeight: "90vh",
        overflowY: "auto",
        boxShadow: "0 20px 40px rgba(0,0,0,0.35)",
        border: `1px solid ${borderColor}`
      }}>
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
              Convierte al alumno suspendido en Alumno Especial y asígnalo a una clase del periodo activo ({periodoActivo})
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

        <div style={{ padding: "20px 24px" }}>
          <div style={{
            padding: "12px 16px",
            backgroundColor: darkMode ? "#0f172a" : "#f1f5f9",
            borderRadius: "10px",
            marginBottom: "18px",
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
            <div style={{ marginBottom: "16px" }}>
              <label style={labelStyle}>
                Carrera del alumno (carrera de origen) <span style={{ color: "#ef4444" }}>*</span>
              </label>
              <select
                value={carreraReal}
                onChange={(e) => setCarreraReal(e.target.value)}
                disabled={guardando || cargando}
                style={selectStyle}
                required
              >
                <option value="">-- Seleccionar Carrera de Origen --</option>
                {carreras.map((c) => (
                  <option key={c.id || c.nombre} value={c.nombre}>
                    {c.nombre}
                  </option>
                ))}
                {carreraReal && !carreras.some(c => c.nombre === carreraReal) && (
                  <option value={carreraReal}>{carreraReal}</option>
                )}
              </select>
            </div>

            <div style={{ marginBottom: "16px" }}>
              <label style={labelStyle}>
                Carrera donde hará la tutoría <span style={{ color: "#ef4444" }}>*</span>
              </label>
              <select
                value={carreraTutoria}
                onChange={(e) => {
                  setCarreraTutoria(e.target.value);
                  setClaseSeleccionada(null);
                  setError("");
                }}
                disabled={guardando || cargando}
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
            </div>

            <SelectorClaseTutoria
              carreras={carreras}
              carreraTutoria={carreraTutoria}
              asignacionesPeriodo={asignacionesPeriodo}
              periodoActivo={periodoActivo}
              claseSeleccionada={claseSeleccionada}
              onSeleccionar={setClaseSeleccionada}
              darkMode={darkMode}
            />

            {claseSeleccionada && (
              <div style={{
                padding: "12px 14px",
                borderRadius: "8px",
                backgroundColor: darkMode ? "#064e3b" : "#ecfdf5",
                border: "1px solid #10b981",
                color: darkMode ? "#d1fae5" : "#065f46",
                fontSize: "13px",
                fontWeight: "600",
                marginBottom: "18px"
              }}>
                El alumno <strong>{alumno.nombre} {alumno.apellido}</strong> ({carreraReal || alumno.carrera}) hará tutoría en{" "}
                <strong>{carreraTutoria} - Ciclo {claseSeleccionada.ciclo} - Sección {claseSeleccionada.seccion}</strong> con el tutor{" "}
                <strong>{claseSeleccionada.tutorNombre}</strong> (periodo {periodoActivo}).
              </div>
            )}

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
                disabled={guardando || !claseSeleccionada}
                style={{
                  padding: "9px 20px",
                  borderRadius: "8px",
                  border: "none",
                  backgroundColor: !claseSeleccionada ? "#94a3b8" : "#d97706",
                  color: "#ffffff",
                  fontSize: "13px",
                  fontWeight: "700",
                  cursor: guardando || !claseSeleccionada ? "not-allowed" : "pointer",
                  boxShadow: claseSeleccionada ? "0 2px 6px rgba(217, 119, 6, 0.3)" : "none"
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
