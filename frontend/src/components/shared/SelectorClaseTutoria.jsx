const normalizarCicloNum = (ciclo) => {
  if (!ciclo) return "";
  const c = String(ciclo).trim().toUpperCase().replace("CICLO", "").trim();
  const mapa = {
    "1": "1", I: "1",
    "2": "2", II: "2",
    "3": "3", III: "3",
    "4": "4", IV: "4",
    "5": "5", V: "5",
    "6": "6", VI: "6",
  };
  return mapa[c] || c;
};

const generarSecciones = (cantidad) => {
  const n = Math.max(1, Math.min(10, parseInt(cantidad, 10) || 4));
  return Array.from({ length: n }, (_, i) => String.fromCharCode(65 + i));
};

export default function SelectorClaseTutoria({
  carreras,
  carreraTutoria,
  asignacionesPeriodo,
  periodoActivo,
  claseSeleccionada,
  onSeleccionar,
  darkMode = false,
}) {
  if (!carreraTutoria) return null;

  const carreraObj = (carreras || []).find((c) => c.nombre === carreraTutoria);
  const duracion = Math.max(1, carreraObj?.duracionCiclos || 6);
  const ciclos = Array.from({ length: duracion }, (_, idx) => String(idx + 1));
  const secciones = generarSecciones(carreraObj?.cantidadSecciones || 4);

  const buscarAsignacion = (ciclo, seccion) => {
    return (asignacionesPeriodo || []).find(
      (a) =>
        a.especialidad &&
        a.especialidad.trim().toLowerCase() === carreraTutoria.trim().toLowerCase() &&
        normalizarCicloNum(a.ciclo) === ciclo &&
        a.grupo &&
        a.grupo.trim().toUpperCase() === seccion
    );
  };

  const tieneAlgunTutorEnCarrera = ciclos.some((c) =>
    secciones.some((s) => Boolean(buscarAsignacion(c, s)))
  );

  const textColor = darkMode ? "#ffffff" : "#0f172a";
  const borderColor = darkMode ? "#253652" : "#e2e8f0";

  return (
    <div style={{ marginBottom: "18px" }}>
      <label
        style={{
          display: "block",
          fontSize: "13px",
          fontWeight: "700",
          color: darkMode ? "#cbd5e1" : "#334155",
          marginBottom: "6px",
        }}
      >
        Selecciona una clase (Ciclo × Sección) — Periodo {periodoActivo}{" "}
        <span style={{ color: "#ef4444" }}>*</span>
      </label>

      {!tieneAlgunTutorEnCarrera ? (
        <div
          style={{
            padding: "14px",
            borderRadius: "8px",
            backgroundColor: darkMode ? "#1e293b" : "#fffbeb",
            border: "1px solid #f59e0b",
            color: darkMode ? "#fcd34d" : "#92400e",
            fontSize: "13px",
            fontWeight: "600",
          }}
        >
          No hay tutores asignados en esta carrera para el periodo activo
        </div>
      ) : (
        <div style={{ overflowX: "auto", border: `1px solid ${borderColor}`, borderRadius: "8px" }}>
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "12px", textAlign: "center" }}>
            <thead>
              <tr
                style={{
                  backgroundColor: darkMode ? "#0f172a" : "#eef2f7",
                  borderBottom: `1px solid ${borderColor}`,
                }}
              >
                <th style={{ padding: "8px", textAlign: "left", color: textColor }}>Ciclo</th>
                {secciones.map((sec) => (
                  <th key={sec} style={{ padding: "8px", color: textColor }}>
                    Sec. {sec}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {ciclos.map((ciclo) => (
                <tr key={ciclo} style={{ borderBottom: `1px solid ${borderColor}` }}>
                  <td style={{ padding: "8px", textAlign: "left", fontWeight: "700", color: textColor }}>
                    Ciclo {ciclo}
                  </td>
                  {secciones.map((sec) => {
                    const asg = buscarAsignacion(ciclo, sec);
                    const tutorNom = asg ? asg.tutorNombre || `Tutor #${asg.tutorId}` : null;
                    const isSelected =
                      claseSeleccionada?.ciclo === ciclo && claseSeleccionada?.seccion === sec;

                    if (!asg) {
                      return (
                        <td
                          key={sec}
                          style={{
                            padding: "6px",
                            backgroundColor: darkMode ? "#111827" : "#f1f5f9",
                            color: "#94a3b8",
                            fontSize: "11px",
                          }}
                        >
                          Sin tutor
                        </td>
                      );
                    }

                    return (
                      <td key={sec} style={{ padding: "4px" }}>
                        <button
                          type="button"
                          onClick={() =>
                            onSeleccionar({ ciclo, seccion: sec, tutorNombre: tutorNom })
                          }
                          style={{
                            width: "100%",
                            padding: "6px 8px",
                            borderRadius: "6px",
                            border: isSelected ? "2px solid #d97706" : `1px solid ${borderColor}`,
                            backgroundColor: isSelected
                              ? darkMode
                                ? "#78350f"
                                : "#fef3c7"
                              : darkMode
                              ? "#1e293b"
                              : "#ffffff",
                            color: textColor,
                            fontSize: "11px",
                            fontWeight: isSelected ? "700" : "500",
                            cursor: "pointer",
                          }}
                        >
                          {tutorNom}
                        </button>
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
