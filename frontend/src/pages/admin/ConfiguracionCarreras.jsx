import { useState, useEffect } from "react";
import api from "../../api/axiosInstance";

const generarLetrasSecciones = (cantidad) => {
  const n = Math.max(1, Math.min(10, parseInt(cantidad, 10) || 4));
  return Array.from({ length: n }, (_, idx) => String.fromCharCode(65 + idx));
};

export default function ConfiguracionCarreras() {
  const [carreras, setCarreras] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState(null);
  const [exito, setExito] = useState(null);
  const [editandoId, setEditandoId] = useState(null);
  const [duracionEditada, setDuracionEditada] = useState(6);
  const [seccionesEditadas, setSeccionesEditadas] = useState(4);
  const [guardando, setGuardando] = useState(false);

  // Estados para Crear Nueva Carrera
  const [mostrarModalCrear, setMostrarModalCrear] = useState(false);
  const [nuevoNombre, setNuevoNombre] = useState("");
  const [nuevaDuracion, setNuevaDuracion] = useState(6);
  const [nuevasSecciones, setNuevasSecciones] = useState(4);
  const [creando, setCreando] = useState(false);
  const [errorModal, setErrorModal] = useState("");

  // Estado para eliminar
  const [eliminandoId, setEliminandoId] = useState(null);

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
    setSeccionesEditadas(c.cantidadSecciones || 4);
    setExito(null);
    setError(null);
  };

  const handleCancelarEdicion = () => {
    setEditandoId(null);
  };

  const handleGuardarDuracion = async (id) => {
    const secNum = parseInt(seccionesEditadas, 10);
    if (isNaN(secNum) || secNum < 1 || secNum > 10) {
      setError("La cantidad de secciones debe estar entre 1 y 10.");
      return;
    }
    setGuardando(true);
    setError(null);
    setExito(null);
    try {
      const res = await api.put(`/api/v1/carreras/${id}/duracion`, {
        duracionCiclos: parseInt(duracionEditada, 10),
        cantidadSecciones: secNum,
      });
      const actualizada = res.data.data;
      setCarreras((prev) =>
        prev.map((c) =>
          c.id === id
            ? { ...c, duracionCiclos: actualizada.duracionCiclos, cantidadSecciones: actualizada.cantidadSecciones }
            : c
        )
      );
      setExito("Carrera actualizada exitosamente.");
      setEditandoId(null);
    } catch (err) {
      setError(err.response?.data?.message || "Error al actualizar la carrera.");
    } finally {
      setGuardando(false);
    }
  };

  const handleCrearCarrera = async (e) => {
    e.preventDefault();
    setErrorModal("");
    if (!nuevoNombre.trim()) {
      setErrorModal("El nombre de la carrera no puede estar vacío.");
      return;
    }
    const secNum = parseInt(nuevasSecciones, 10);
    if (isNaN(secNum) || secNum < 1 || secNum > 10) {
      setErrorModal("La cantidad de secciones debe estar entre 1 y 10.");
      return;
    }

    setCreando(true);
    try {
      const res = await api.post("/api/v1/carreras", {
        nombre: nuevoNombre.trim(),
        duracionCiclos: parseInt(nuevaDuracion, 10),
        cantidadSecciones: secNum,
      });
      const creada = res.data.data;
      setCarreras((prev) => [...prev, creada]);
      setExito(`Carrera '${creada.nombre}' creada exitosamente.`);
      setMostrarModalCrear(false);
      setNuevoNombre("");
      setNuevaDuracion(6);
      setNuevasSecciones(4);
    } catch (err) {
      setErrorModal(err.response?.data?.message || "Error al crear la carrera.");
    } finally {
      setCreando(false);
    }
  };

  const handleEliminarCarrera = async (c) => {
    const confirmar = window.confirm(
      `¿Estás seguro de eliminar la carrera "${c.nombre}"?\nEsta acción no se puede deshacer si no está en uso.`
    );
    if (!confirmar) return;

    setEliminandoId(c.id);
    setError(null);
    setExito(null);
    try {
      await api.delete(`/api/v1/carreras/${c.id}`);
      setCarreras((prev) => prev.filter((item) => item.id !== c.id));
      setExito(`Carrera "${c.nombre}" eliminada exitosamente.`);
    } catch (err) {
      setError(err.response?.data?.message || `Error al eliminar la carrera "${c.nombre}".`);
    } finally {
      setEliminandoId(null);
    }
  };

  return (
    <div style={{ padding: "24px", maxWidth: "900px", margin: "0 auto" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "20px", flexWrap: "wrap", gap: "12px" }}>
        <div>
          <h2 style={{ fontSize: "20px", fontWeight: "700", color: "var(--color-text)", margin: 0 }}>
            Configuración de Carreras y Duración
          </h2>
          <p style={{ color: "var(--color-text-light)", fontSize: "13px", marginTop: "4px" }}>
            Administra las carreras y su duración oficial (4 o 6 ciclos). Esto calcula el porcentaje de entrevistas esperadas por alumno.
          </p>
        </div>
        <button
          onClick={() => {
            setNuevoNombre("");
            setNuevaDuracion(6);
            setNuevasSecciones(4);
            setErrorModal("");
            setMostrarModalCrear(true);
          }}
          style={{
            backgroundColor: "#0284c7",
            color: "white",
            border: "none",
            padding: "9px 18px",
            borderRadius: "6px",
            fontSize: "13px",
            fontWeight: "700",
            cursor: "pointer",
            boxShadow: "0 2px 4px rgba(2, 132, 199, 0.2)"
          }}
        >
          + Nueva carrera
        </button>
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
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)", width: "160px" }}>Duración (Ciclos)</th>
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)", width: "210px" }}>Secciones</th>
                <th style={{ padding: "12px 16px", fontWeight: "600", color: "var(--color-text)", width: "200px", textAlign: "right" }}>Acción</th>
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
                    <td style={{ padding: "12px 16px" }}>
                      {enEdicion ? (
                        <input
                          type="number"
                          min={1}
                          max={10}
                          value={seccionesEditadas}
                          onChange={(e) => setSeccionesEditadas(e.target.value)}
                          style={{
                            width: "75px",
                            padding: "6px 10px",
                            borderRadius: "4px",
                            border: "1px solid var(--color-border)",
                            fontSize: "13px"
                          }}
                        />
                      ) : (
                        <span style={{ fontSize: "12px", color: "#334155", fontWeight: "600" }}>
                          {c.cantidadSecciones || 4} ({generarLetrasSecciones(c.cantidadSecciones || 4).join(", ")})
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
                              fontWeight: "600",
                              cursor: guardando ? "not-allowed" : "pointer"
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
                              fontSize: "12px",
                              cursor: "pointer"
                            }}
                          >
                            Cancelar
                          </button>
                        </div>
                      ) : (
                        <div style={{ display: "flex", gap: "6px", justifyContent: "flex-end" }}>
                          <button
                            onClick={() => handleIniciarEdicion(c)}
                            style={{
                              backgroundColor: "var(--color-secondary)",
                              color: "white",
                              padding: "6px 12px",
                              borderRadius: "4px",
                              fontSize: "12px",
                              fontWeight: "600",
                              cursor: "pointer"
                            }}
                          >
                            Modificar
                          </button>
                          <button
                            onClick={() => handleEliminarCarrera(c)}
                            disabled={eliminandoId === c.id}
                            style={{
                              backgroundColor: "#dc2626",
                              color: "white",
                              border: "none",
                              padding: "6px 12px",
                              borderRadius: "4px",
                              fontSize: "12px",
                              fontWeight: "600",
                              cursor: eliminandoId === c.id ? "not-allowed" : "pointer",
                              opacity: eliminandoId === c.id ? 0.6 : 1
                            }}
                          >
                            {eliminandoId === c.id ? "..." : "Eliminar"}
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {/* Modal para Crear Nueva Carrera */}
      {mostrarModalCrear && (
        <div style={{
          position: "fixed",
          top: 0,
          left: 0,
          width: "100vw",
          height: "100vh",
          backgroundColor: "rgba(0,0,0,0.5)",
          display: "flex",
          justifyContent: "center",
          alignItems: "center",
          zIndex: 9999,
          padding: "16px"
        }}>
          <div style={{
            backgroundColor: "white",
            borderRadius: "12px",
            width: "100%",
            maxWidth: "480px",
            boxShadow: "0 20px 25px -5px rgba(0, 0, 0, 0.1)",
            padding: "24px"
          }}>
            <h3 style={{ margin: "0 0 16px 0", fontSize: "18px", fontWeight: "700", color: "var(--color-text)" }}>
              Nueva Carrera
            </h3>

            {errorModal && (
              <div style={{
                backgroundColor: "#fff5f5",
                border: "1px solid #fed7d7",
                color: "var(--color-danger)",
                padding: "8px 12px",
                borderRadius: "6px",
                fontSize: "13px",
                marginBottom: "16px"
              }}>
                {errorModal}
              </div>
            )}

            <form onSubmit={handleCrearCarrera}>
              <div style={{ marginBottom: "16px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: "600", color: "#334155", marginBottom: "6px" }}>
                  Nombre de la carrera <span style={{ color: "#ef4444" }}>*</span>
                </label>
                <input
                  type="text"
                  value={nuevoNombre}
                  onChange={(e) => setNuevoNombre(e.target.value)}
                  placeholder="Ej. Big Data y Ciencia de Datos"
                  required
                  style={{
                    width: "100%",
                    padding: "9px 12px",
                    borderRadius: "6px",
                    border: "1px solid var(--color-border)",
                    fontSize: "14px",
                    boxSizing: "border-box"
                  }}
                />
              </div>

              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: "600", color: "#334155", marginBottom: "6px" }}>
                  Duración oficial (Ciclos) <span style={{ color: "#ef4444" }}>*</span>
                </label>
                <select
                  value={nuevaDuracion}
                  onChange={(e) => setNuevaDuracion(e.target.value)}
                  style={{
                    width: "100%",
                    padding: "9px 12px",
                    borderRadius: "6px",
                    border: "1px solid var(--color-border)",
                    fontSize: "14px",
                    boxSizing: "border-box"
                  }}
                >
                  <option value={4}>4 ciclos (Técnico)</option>
                  <option value={6}>6 ciclos (Tecnológico / Profesional)</option>
                </select>
              </div>

              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: "600", color: "#334155", marginBottom: "6px" }}>
                  Cantidad de secciones (1 a 10) <span style={{ color: "#ef4444" }}>*</span>
                </label>
                <input
                  type="number"
                  min={1}
                  max={10}
                  value={nuevasSecciones}
                  onChange={(e) => setNuevasSecciones(e.target.value)}
                  required
                  style={{
                    width: "100%",
                    padding: "9px 12px",
                    borderRadius: "6px",
                    border: "1px solid var(--color-border)",
                    fontSize: "14px",
                    boxSizing: "border-box"
                  }}
                />
                <span style={{ fontSize: "11px", color: "#64748b", marginTop: "4px", display: "block" }}>
                  Secciones generadas: {generarLetrasSecciones(nuevasSecciones).join(", ")}
                </span>
              </div>

              <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                <button
                  type="button"
                  onClick={() => setMostrarModalCrear(false)}
                  disabled={creando}
                  style={{
                    padding: "8px 16px",
                    borderRadius: "6px",
                    border: "1px solid var(--color-border)",
                    backgroundColor: "transparent",
                    color: "#64748b",
                    fontSize: "13px",
                    fontWeight: "600",
                    cursor: "pointer"
                  }}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={creando}
                  style={{
                    padding: "8px 18px",
                    borderRadius: "6px",
                    border: "none",
                    backgroundColor: "#0284c7",
                    color: "white",
                    fontSize: "13px",
                    fontWeight: "700",
                    cursor: creando ? "not-allowed" : "pointer"
                  }}
                >
                  {creando ? "Guardando..." : "Crear Carrera"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
