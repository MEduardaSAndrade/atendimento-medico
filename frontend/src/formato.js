// Funções de formatação usadas nas telas.

/** "2027-01-20 10:00:00" → "20/01/2027 às 10:00" */
export function formatarDataHora(valor) {
  if (!valor) return '-';
  const [data, hora = ''] = valor.replace('T', ' ').split(' ');
  const [ano, mes, dia] = data.split('-');
  return `${dia}/${mes}/${ano} às ${hora.slice(0, 5)}`;
}

/** Valor mínimo para um <input type="datetime-local">: agora, no fuso do navegador. */
export function agoraParaInput() {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

/** "2027-01-20 10:00:00" → "2027-01-20T10:00" (para preencher o datetime-local). */
export function paraInput(valor) {
  return valor ? valor.replace(' ', 'T').slice(0, 16) : '';
}

export const ROTULO_PERFIL = { secretaria: 'Secretária', medico: 'Médico(a)', paciente: 'Paciente' };
