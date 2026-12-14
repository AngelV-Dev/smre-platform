/**
 * Helpers de periodo académico (frontend).
 * Formato canónico: "2026-I" / "2026-II"
 * Acepta: "2026-1", "2026-I", "2026-01", "2026 - 1", "2026-i", "2026-ii", "2026-2", etc.
 */

export const normalizarPeriodo = (periodo) => {
  if (!periodo) return '';
  const trimmed = periodo.toString().trim();
  const match = trimmed.match(/^(\d{4})\s*[-/]?\s*(0?1|0?2|i{1,2}|I{1,2})$/i);
  if (match) {
    const anio = match[1];
    const suf = match[2].toUpperCase();
    if (suf === '1' || suf === '01' || suf === 'I') return `${anio}-I`;
    if (suf === '2' || suf === '02' || suf === 'II') return `${anio}-II`;
  }
  return trimmed.toUpperCase();
};

/**
 * Periodo actual según la fecha del cliente (misma regla que el backend):
 * enero–junio => año-I, julio–diciembre => año-II
 */
export const getPeriodoActual = (fecha = new Date()) => {
  const mes = fecha.getMonth() + 1; // getMonth() es 0-based
  return mes <= 6 ? `${fecha.getFullYear()}-I` : `${fecha.getFullYear()}-II`;
};

export const sonPeriodosEquivalentes = (p1, p2) => {
  if (!p1 || !p2) return false;
  return normalizarPeriodo(p1) === normalizarPeriodo(p2);
};
