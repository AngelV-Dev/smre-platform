import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";
import { normalizarPeriodo } from "../../utils/periodoHelper";
import "../layout/Layout.css";

const AsignacionTutorModal = ({ isOpen, onClose, onSaved, periodoDefault = "2026-II" }) => {
  const [tutores, setTutores] = useState([]);
  const [carreras, setCarreras] = useState([]);
  const [loadingTutores, setLoadingTutores] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const [form, setForm] = useState({
    tutorId: "",
    periodo: periodoDefault || "2026-II",
    especialidad: "",
    ciclo: "",
    grupo: "",
    secciones: "",
  });

  useEffect(() => {
    if (!isOpen) return;
    const cargarDatos = async () => {
      setLoadingTutores(true);
      try {
        const [resTutores, resCarreras] = await Promise.all([
          api.get("/api/v1/admin/tutores?soloHabilitadosPeriodoActivo=true"),
          api.get("/api/v1/carreras"),
        ]);
        setTutores(resTutores.data.data || []);
        setCarreras(resCarreras.data.data || []);
      } catch {
        setTutores([]);
        setCarreras([]);
      } finally {
        setLoadingTutores(false);
      }
    };
    cargarDatos();
    // Reset form on open con periodo activo
    setForm({ tutorId: "", periodo: periodoDefault || "2026-II", especialidad: "", ciclo: "", grupo: "", secciones: "" });
    setError("");
  }, [isOpen, periodoDefault]);

  if (!isOpen) return null;

  const carreraSeleccionada = carreras.find((c) => c.nombre === form.especialidad);
  const ciclosDisponibles = Array.from(
    { length: Math.max(1, carreraSeleccionada?.duracionCiclos || 6) },
    (_, i) => String(i + 1)
  );
  const gruposDisponibles = Array.from(
    { length: Math.max(1, Math.min(10, carreraSeleccionada?.cantidadSecciones || 4)) },
    (_, i) => String.fromCharCode(65 + i)
  );

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSaving(true);
    try {
      await api.post("/api/v1/admin/asignaciones", {
        tutorId: parseInt(form.tutorId),
        periodo: normalizarPeriodo(form.periodo) || form.periodo,
        especialidad: form.especialidad,
        ciclo: form.ciclo,
        grupo: form.grupo,
        secciones: form.secciones || form.grupo,
      });
      onSaved?.();
      onClose();
    } catch (err) {
      setError(err.response?.data?.message || "Error al guardar la asignación.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <h2>Nueva Asignación</h2>

        {error && (
          <div style={{
            backgroundColor: "#fef2f2",
            border: "1px solid #fecaca",
            color: "#b91c1c",
            borderRadius: "8px",
            padding: "10px 14px",
            fontSize: "13px",
            marginBottom: "12px",
          }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          {/* Tutor */}
          <div className="modal-form-group">
            <label>Tutor</label>
            <select name="tutorId" value={form.tutorId} onChange={handleChange} required>
              <option value="">
                {loadingTutores ? "Cargando tutores..." : "Seleccionar tutor..."}
              </option>
              {tutores.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.nombre} {t.apellido}
                </option>
              ))}
            </select>
          </div>

          {/* Carrera */}
          <div className="modal-form-group">
            <label>Carrera</label>
            <select name="especialidad" value={form.especialidad} onChange={handleChange} required>
              <option value="">Seleccionar carrera...</option>
              {carreras.map((c) => (
                <option key={c.id || c.nombre} value={c.nombre}>{c.nombre}</option>
              ))}
            </select>
          </div>

          {/* Ciclo */}
          <div className="modal-form-group">
            <label>Ciclo</label>
            <select name="ciclo" value={form.ciclo} onChange={handleChange} required>
              <option value="">Seleccionar ciclo...</option>
              {ciclosDisponibles.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>

          {/* Grupo */}
          <div className="modal-form-group">
            <label>Grupo / Sección</label>
            <select name="grupo" value={form.grupo} onChange={handleChange} required>
              <option value="">Seleccionar sección...</option>
              {gruposDisponibles.map((g) => (
                <option key={g} value={g}>{g}</option>
              ))}
            </select>
          </div>

          {/* Período */}
          <div className="modal-form-group">
            <label>Período</label>
            <input
              type="text"
              name="periodo"
              value={form.periodo}
              onChange={handleChange}
              placeholder="Ej: 2026-1"
              required
            />
          </div>

          <div className="modal-buttons">
            <button type="button" className="btn-cancel" onClick={onClose} disabled={saving}>
              Cancelar
            </button>
            <button type="submit" className="btn-save" disabled={saving}>
              {saving ? "Guardando..." : "Guardar"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default AsignacionTutorModal;