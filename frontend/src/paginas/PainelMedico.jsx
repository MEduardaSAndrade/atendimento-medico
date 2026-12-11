import { useCallback, useEffect, useState } from 'react';
import { FaCheck } from 'react-icons/fa';
import api, { mensagemDeErro } from '../api';
import Layout from '../componentes/Layout.jsx';
import StatusConsulta from '../componentes/StatusConsulta.jsx';
import Aviso from '../componentes/Aviso.jsx';
import { formatarDataHora } from '../formato';

/** Painel do médico: a própria agenda e o registro de atendimento (RF09). */
export default function PainelMedico() {
  const [consultas, setConsultas] = useState([]);
  const [filtro, setFiltro] = useState('agendada');
  const [carregando, setCarregando] = useState(true);
  const [erroCarga, setErroCarga] = useState('');

  const carregar = useCallback(async () => {
    const { data } = await api.get('/consultas/medico');
    setConsultas(data);
  }, []);

  useEffect(() => {
    carregar()
      .catch((err) => setErroCarga(mensagemDeErro(err)))
      .finally(() => setCarregando(false));
  }, [carregar]);

  const visiveis = consultas.filter((c) => filtro === 'todas' || c.status === filtro);

  return (
    <Layout titulo="Minha agenda">
      <div className="filtro">
        <button type="button" className={`botao ${filtro === 'agendada' ? '' : 'botao-secundario'}`} onClick={() => setFiltro('agendada')}>
          A atender
        </button>
        <button type="button" className={`botao ${filtro === 'todas' ? '' : 'botao-secundario'}`} onClick={() => setFiltro('todas')}>
          Todas
        </button>
      </div>

      <Aviso>{erroCarga}</Aviso>
      {carregando && <p className="carregando">Carregando...</p>}
      {!carregando && visiveis.length === 0 && <p className="vazio">Nenhuma consulta para mostrar.</p>}

      <div className="lista-consultas">
        {visiveis.map((c) => (
          <ConsultaDoMedico key={c.id} consulta={c} aoRegistrar={carregar} />
        ))}
      </div>
    </Layout>
  );
}

function ConsultaDoMedico({ consulta, aoRegistrar }) {
  const [observacoes, setObservacoes] = useState('');
  const [aviso, setAviso] = useState({ tipo: 'erro', texto: '' });
  const [enviando, setEnviando] = useState(false);

  async function registrar() {
    setAviso({ tipo: 'erro', texto: '' });
    if (!observacoes.trim()) {
      setAviso({ tipo: 'erro', texto: 'Escreva as observações do atendimento.' });
      return;
    }
    setEnviando(true);
    try {
      await api.patch(`/consultas/${consulta.id}/atendimento`, { observacoes });
      await aoRegistrar();
    } catch (err) {
      setAviso({ tipo: 'erro', texto: mensagemDeErro(err) });
      setEnviando(false);
    }
  }

  return (
    <article className="consulta-item">
      <header>
        <span className="quando">{formatarDataHora(consulta.data_hora)}</span>
        <StatusConsulta status={consulta.status} />
      </header>
      <p>Paciente: <strong>{consulta.paciente_nome}</strong></p>

      {consulta.status === 'agendada' && (
        <>
          <textarea
            placeholder="Observações / diagnóstico do atendimento"
            value={observacoes}
            onChange={(e) => setObservacoes(e.target.value)}
            aria-label={`Observações da consulta de ${consulta.paciente_nome}`}
          />
          <button type="button" className="botao" disabled={enviando} onClick={registrar}>
            <FaCheck aria-hidden="true" /> {enviando ? 'Registrando...' : 'Registrar atendimento'}
          </button>
          <Aviso tipo={aviso.tipo}>{aviso.texto}</Aviso>
        </>
      )}

      {consulta.observacoes && <p className="observacoes">{consulta.observacoes}</p>}
    </article>
  );
}
