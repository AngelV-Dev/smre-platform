import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";

export default function ConfiguracionCarreras() {
  const [carreras, setCarreras] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState(null);
  const [exito, setExito] = useState(null);
  const [editandoId, setEditandoId] = useState(null);
  const [duracionEditada, setDuracionEditada] = useState(6);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    cargarCarreras();
  }, []);

  const cargarCarreras = async () => {
    setCargando(true);
    setError(null);
    try {
      const res = await api.get("/api/v1/carreras");
      setCarreras(res.data.data || []);
    } catch {
      setError("No se pudieron cargar las carreras.");
    } finally {
      setCargando(false);
    }
  };

  const handleIniciarEdicion = (c) => {
    setEditandoId(c.id);
    setDuracionEditada(c.duracionCiclos || 6);
    setExito(null);
    setError(null);
  };

  const handleCancelarEdicion = () => {
    setEditandoId(null);
  };

  const handleGuardarDuracion = async (id) => {
    setGuardando(true);
    setError(null);
    setExito(null);
    try {
      const res = await api.put(`/api/v1/carreras/${id}/duracion`, {
        duracionCiclos: parseInt(duracionEditada, 10),
      });
      const actualizada = res.data.data;
      setCarreras((prev) =>
        prev.map((c) => (c.id === id ? { ...c, duracionCiclos: actualizada.duracionCiclos } : c))
      );
      setExito("Duración actualizada exitosamente.");
      setEditandoId(null);
    } catch (err) {
      setError(err.response?.data?.message || "Error al actualizar duración.");
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div style={{ padding: "24px", maxWidth: "900px", margin: "0 auto" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "20px" }}>
        <div>
          <h2 style={{ fontSize: "20px", fontWeight: "700", color: "var(--color-text)", margin: 0 }}>
            Configuración de Carreras y Duración
          </h2>
          <p style={{ color: "var(--color-text-light)", fontSize: "13px", marginTop: "4px" }}>
            Administra la duración oficial en ciclos (4 o 6 ciclos) para cada carrera. Esto calcula el porcentaje de entrevistas esperadas por alumno.
          </p>
        </div>
      </div>

      {exito && (
        <div style={{
          backgroundColor: "#f0fff4",
          border: "1px solid #9ae6b4",
          color: "#276749",
          padding: "10px 16px",
          borderRadius: "6px",
          fontSize: "13px",
          marginBottom: "16px"
        }}>
          {exito}
        </div>
      )}

      {error && (
        <div style={{
          backgroundColor: "#fff5f5",
          border: "1px solid #fed7d7",
          color: "var(--color-danger)",
          padding: "10px 16px",
          borderRadius: "6px",
          fontSize: "13px",
          marginBottom: "16px"
        }}>
          {error}
        </div>
      )}

      {cargando ? (
        <p style={{ color: "var(--color-text-light)", fontSize: "13px" }}>Cargando carreras...</p>
      ) : (
        <div style={{
          backgroundColor: "var(--color-white)",
          borderRadius: "8px",
          boxShadow: "0 1px 4px rgba(0,0,0,0.06)",
          overflow: "hidden",
          border: "1px solid var(--color-border)"
        }}>
          <table style={{ width: "100%", borderCollapse: "collapse", textAlign: "left", fontSize: "13px" }}>
            <thead>
              <tr style={{ backgroundColor: "#f8fafc", borderBottom: "1px solid var(--color-border)" }}>
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)" }}>Carrera</th>
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)", width: "180px" }}>Duración (Ciclos)</th>
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)", width: "160px", textAlign: "right" }}>Acción</th>
              </tr>
            </thead>
            <tbody>
              {carreras.map((c) => {
                const enEdicion = editandoId === c.id;
                return (
                  <tr key={c.id} style={{ borderBottom: "1px solid var(--color-border)" }}>
                    <td style={{ padding: "12px 16px", fontWeight: "500", color: "var(--color-text)" }}>
                      {c.nombre}
                    </td>
                    <td style={{ padding: "12px 16px" }}>
                      {enEdicion ? (
                        <select
                          value={duracionEditada}
                          onChange={(e) => setDuracionEditada(e.target.value)}
                          style={{
                            padding: "6px 10px",
                            borderRadius: "4px",
                            border: "1px solid var(--color-border)",
                            fontSize: "13px"
                          }}
                        >
                          <option value={4}>4 ciclos</option>
                          <option value={6}>6 ciclos</option>
                        </select>
                      ) : (
                        <span style={{
                          display: "inline-block",
                          padding: "4px 10px",
                          borderRadius: "12px",
                          backgroundColor: c.duracionCiclos === 4 ? "#ebf8ff" : "#f0fff4",
                          color: c.duracionCiclos === 4 ? "#2b6cb0" : "#276749",
                          fontWeight: "600",
                          fontSize: "12px"
                        }}>
                          {c.duracionCiclos} ciclos
                        </span>
                      )}
                    </td>
                    <td style={{ padding: "12px 16px", textAlign: "right" }}>
                      {enEdicion ? (
                        <div style={{ display: "flex", gap: "6px", justifyContent: "flex-end" }}>
                          <button
                            onClick={() => handleGuardarDuracion(c.id)}
                            disabled={guardando}
                            style={{
                              backgroundColor: "#2e7d32",
                              color: "white",
                              padding: "6px 12px",
                              borderRadius: "4px",
                              fontSize: "12px",
                              fontWeight: "600"
                            }}
                          >
                            {guardando ? "..." : "Guardar"}
                          </button>
                          <button
                            onClick={handleCancelarEdicion}
                            style={{
                              backgroundColor: "#edf2f7",
                              color: "#4a5568",
                              padding: "6px 12px",
                              borderRadius: "4px",
                              fontSize: "12px"
                            }}
                          >
                            Cancelar
                          </button>
                        </div>
                      ) : (
                        <button
                          onClick={() => handleIniciarEdicion(c)}
                          style={{
                            backgroundColor: "var(--color-secondary)",
                            color: "white",
                            padding: "6px 12px",
                            borderRadius: "4px",
                            fontSize: "12px",
                            fontWeight: "600"
                          }}
                        >
                          Modificar
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
