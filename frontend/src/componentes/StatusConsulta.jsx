const ROTULOS = { agendada: 'Agendada', realizada: 'Realizada', cancelada: 'Cancelada' };

export default function StatusConsulta({ status }) {
  return <span className={`status status-${status}`}>{ROTULOS[status] || status}</span>;
}
