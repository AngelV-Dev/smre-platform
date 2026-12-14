import { useEffect, useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import Semaforo from "../../components/shared/Semaforo";
import TablaGenerica from "../../components/shared/TablaGenerica";
import api from "../../api/axiosInstance";
import { useAuth } from "../../context/AuthContext";

export default function HistorialEntrevistas() {
  const { alumnoId } = useParams();
  const navigate = useNavigate();
  const { auth } = useAuth();
  const user = auth?.user;
  const rawRole = (user?.role || user?.rol || "").toUpperCase().trim();
  const isAdmin = rawRole === "ADMIN" || rawRole === "ADMIN_TUTOR";
  const [historial, setHistorial] = useState([]);
  const [alumno, setAlumno] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState(null);
  const [exportando, setExportando] = useState(false);

  useEffect(() => {
    // Cargar información del alumno
    api
      .get(`/api/v1/students/${alumnoId}`)
      .then((res) => {
        setAlumno(res.data.data ?? res.data);
      })
      .catch(() => {
        // Si no responde ese endpoint, continuará con lo recibido del historial
      });

    api
      .get(`/api/entrevistas/historial/${alumnoId}`)
      .then((res) => {
        const data = res.data.data ?? res.data;
        if (Array.isArray(data)) {
          setHistorial(data);
          if (data.length > 0 && !alumno) {
            setAlumno({
              id: data[0].alumnoId,
              nombre: data[0].alumnoNombre,
              apellido: data[0].alumnoApellido,
            });
          }
        } else {
          setAlumno(data.alumno ?? null);
          setHistorial(data.entrevistas ?? []);
        }
      })
      .catch((err) => {
        if (err.response?.status === 403) {
          setError(err.response?.data?.message || "No tienes acceso al historial de este alumno");
        } else {
          setError("No se pudo cargar el historial.");
        }
      })
      .finally(() => setCargando(false));
  }, [alumnoId]);

  const handleExportarExcel = async () => {
    setExportando(true);
    try {
      const response = await api.get(`/api/entrevistas/alumno/${alumnoId}/exportar-excel`, {
        responseType: "blob",
      });
      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement("a");
      link.href = url;
      link.setAttribute("download", `historial_entrevistas_alumno_${alumnoId}.xlsx`);
      document.body.appendChild(link);
      link.click();
      link.remove();
    } catch {
      alert("Error al descargar el archivo Excel.");
    } finally {
      setExportando(false);
    }
  };

  const headers = ["Fecha", "Puntaje", "Nivel de Riesgo", "Tutor", "Acciones"];

  const filas = historial.map((e) => [
    e.fecha ? new Date(e.fecha).toLocaleDateString("es-PE", { day: "2-digit", month: "short", year: "numeric" }) : "—",
    e.puntajeTotal ?? "—",
    <Semaforo key={`sem-${e.entrevistaId}`} nivelRiesgo={e.nivelRiesgo} />,
    e.tutorNombre ?? "—",
    <button
      key={`btn-${e.entrevistaId}`}
      onClick={() => navigate(`/admin/entrevistas/${e.entrevistaId}`)}
      style={{ backgroundColor: "var(--color-secondary)", color: "white", padding: "4px 12px", borderRadius: "4px", fontSize: "12px", fontWeight: "600" }}
    >
      Ver resultado
    </button>,
  ]);

  if (cargando) {
    return (
      <div style={{ display: "flex", justifyContent: "center", alignItems: "center", minHeight: "60vh" }}>
        <div style={{ textAlign: "center" }}>
          <div style={{
            width: "40px", height: "40px", border: "3px solid var(--color-border)",
            borderTop: "3px solid var(--color-secondary)", borderRadius: "50%",
            animation: "spin 0.8s linear infinite", margin: "0 auto 12px"
          }} />
          <p style={{ color: "var(--color-text-light)", fontSize: "13px" }}>Cargando historial...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div style={{ padding: "24px" }}>
        <div style={{
          backgroundColor: "#fff5f5", border: "1px solid #fed7d7",
          color: "var(--color-danger)", borderRadius: "8px", padding: "16px", marginBottom: "16px", fontSize: "13px"
        }}>
          {error}
        </div>
        <button
          onClick={() => navigate(-1)}
          style={{ backgroundColor: "var(--color-secondary)", color: "white", padding: "8px 20px", borderRadius: "6px", fontSize: "13px", fontWeight: "600" }}
        >
          Volver
        </button>
      </div>
    );
  }

  return (
    <div style={{ padding: "24px" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "24px" }}>
        <div>
          <h2 style={{ fontSize: "20px", fontWeight: "700", color: "var(--color-text)", margin: "0 0 4px" }}>
            Historial de Entrevistas
          </h2>
          {alumno && (
            <p style={{ color: "var(--color-text-light)", fontSize: "13px", margin: 0 }}>
              {alumno.nombre} {alumno.apellido} {alumno.codigo ? `— ${alumno.codigo}` : ""} {alumno.carrera ? `(${alumno.carrera})` : ""}
            </p>
          )}
        </div>
        <div style={{ display: "flex", gap: "10px" }}>
          {isAdmin && (<button
            onClick={handleExportarExcel}
            disabled={exportando}
            style={{
              backgroundColor: "#2e7d32",
              color: "white",
              padding: "8px 16px",
              borderRadius: "6px",
              fontSize: "12px",
              fontWeight: "600",
              cursor: exportando ? "not-allowed" : "pointer",
              display: "flex",
              alignItems: "center",
              gap: "6px"
            }}
          >
            📊 {exportando ? "Descargando..." : "Descargar Excel General"}
          </button>)}
          <button
            onClick={() => navigate(-1)}
            style={{ backgroundColor: "var(--color-secondary)", color: "white", padding: "8px 16px", borderRadius: "6px", fontSize: "12px", fontWeight: "600" }}
          >
            ← Volver
          </button>
        </div>
      </div>

      {historial.length === 0 ? (
        <div style={{ textAlign: "center", padding: "64px 0", color: "var(--color-text-light)" }}>
          <p style={{ fontSize: "3rem", marginBottom: "12px" }}>📋</p>
          <p style={{ fontSize: "14px" }}>Este alumno aún no tiene entrevistas registradas.</p>
        </div>
      ) : (
        <div style={{ backgroundColor: "var(--color-white)", borderRadius: "8px", boxShadow: "0 1px 4px rgba(0,0,0,0.06)", overflow: "hidden" }}>
          <TablaGenerica headers={headers} data={filas} />
        </div>
      )}
    </div>
  );
}