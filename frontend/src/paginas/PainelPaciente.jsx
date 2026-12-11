import { useEffect, useState } from 'react';
import api, { mensagemDeErro } from '../api';
import Layout from '../componentes/Layout.jsx';
import StatusConsulta from '../componentes/StatusConsulta.jsx';
import Aviso from '../componentes/Aviso.jsx';
import { formatarDataHora } from '../formato';

/** Painel do paciente: lista das próprias consultas (RF10). */
export default function PainelPaciente() {
  const [consultas, setConsultas] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  useEffect(() => {
    api.get('/consultas/minhas')
      .then(({ data }) => setConsultas(data))
      .catch((err) => setErro(mensagemDeErro(err)))
      .finally(() => setCarregando(false));
  }, []);

  return (
    <Layout titulo="Minhas consultas">
      <Aviso>{erro}</Aviso>
      {carregando && <p className="carregando">Carregando...</p>}
      {!carregando && !erro && consultas.length === 0 && (
        <p className="vazio">Você ainda não tem consultas. Procure a secretária para agendar.</p>
      )}

      <div className="lista-consultas">
        {consultas.map((c) => (
          <article key={c.id} className="consulta-item">
            <header>
              <span className="quando">{formatarDataHora(c.data_hora)}</span>
              <StatusConsulta status={c.status} />
            </header>
            <p>
              Médico(a): <strong>{c.medico_nome}</strong>
              {c.medico_especialidade && ` · ${c.medico_especialidade}`}
            </p>
            {c.status === 'realizada' && c.observacoes && (
              <p className="observacoes">{c.observacoes}</p>
            )}
          </article>
        ))}
      </div>
    </Layout>
  );
}
