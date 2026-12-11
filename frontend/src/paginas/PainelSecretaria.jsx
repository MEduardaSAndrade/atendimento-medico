import { useCallback, useEffect, useState } from 'react';
import { FaCalendarPlus, FaListUl, FaUserPlus } from 'react-icons/fa';
import api, { mensagemDeErro } from '../api';
import Layout from '../componentes/Layout.jsx';
import StatusConsulta from '../componentes/StatusConsulta.jsx';
import Aviso from '../componentes/Aviso.jsx';
import { agoraParaInput, formatarDataHora, paraInput } from '../formato';

/** Painel da secretária: consultas, agendamento e cadastro de pacientes (RF08). */
export default function PainelSecretaria() {
  const [aba, setAba] = useState('consultas');
  const [consultas, setConsultas] = useState([]);
  const [pacientes, setPacientes] = useState([]);
  const [medicos, setMedicos] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [erroCarga, setErroCarga] = useState('');

  const carregarConsultas = useCallback(async () => {
    const { data } = await api.get('/consultas');
    setConsultas(data);
  }, []);

  const carregarPessoas = useCallback(async () => {
    const [p, m] = await Promise.all([
      api.get('/usuarios', { params: { perfil: 'paciente' } }),
      api.get('/usuarios', { params: { perfil: 'medico' } }),
    ]);
    setPacientes(p.data);
    setMedicos(m.data);
  }, []);

  // Carrega os dados quando o painel é montado (RNF04).
  useEffect(() => {
    Promise.all([carregarConsultas(), carregarPessoas()])
      .catch((err) => setErroCarga(mensagemDeErro(err)))
      .finally(() => setCarregando(false));
  }, [carregarConsultas, carregarPessoas]);

  return (
    <Layout titulo="Painel da secretária">
      <nav className="abas" aria-label="Seções">
        <button type="button" className={aba === 'consultas' ? 'ativa' : ''} onClick={() => setAba('consultas')}>
          <FaListUl aria-hidden="true" /> Consultas
        </button>
        <button type="button" className={aba === 'agendar' ? 'ativa' : ''} onClick={() => setAba('agendar')}>
          <FaCalendarPlus aria-hidden="true" /> Agendar consulta
        </button>
        <button type="button" className={aba === 'paciente' ? 'ativa' : ''} onClick={() => setAba('paciente')}>
          <FaUserPlus aria-hidden="true" /> Cadastrar paciente
        </button>
      </nav>

      <Aviso>{erroCarga}</Aviso>
      {carregando ? (
        <p className="carregando">Carregando...</p>
      ) : (
        <>
          {aba === 'consultas' && (
            <ListaConsultas consultas={consultas} aoAlterar={carregarConsultas} />
          )}
          {aba === 'agendar' && (
            <AgendarConsulta pacientes={pacientes} medicos={medicos} aoAgendar={carregarConsultas} />
          )}
          {aba === 'paciente' && <CadastrarPaciente aoCadastrar={carregarPessoas} />}
        </>
      )}
    </Layout>
  );
}

/* ------------------------------------------------------------------ */

function ListaConsultas({ consultas, aoAlterar }) {
  const [filtro, setFiltro] = useState('todas');
  const [remarcando, setRemarcando] = useState(null); // id da consulta em edição
  const [novaData, setNovaData] = useState('');
  const [aviso, setAviso] = useState({ id: null, tipo: 'erro', texto: '' });
  const [ocupado, setOcupado] = useState(false);

  const visiveis = consultas.filter((c) => filtro === 'todas' || c.status === filtro);

  async function alterar(consulta, corpo, sucesso) {
    setOcupado(true);
    setAviso({ id: null, tipo: 'erro', texto: '' });
    try {
      await api.patch(`/consultas/${consulta.id}`, corpo);
      await aoAlterar();
      setRemarcando(null);
      setAviso({ id: consulta.id, tipo: 'sucesso', texto: sucesso });
    } catch (err) {
      setAviso({ id: consulta.id, tipo: 'erro', texto: mensagemDeErro(err) });
    } finally {
      setOcupado(false);
    }
  }

  function cancelar(consulta) {
    const ok = window.confirm(
      `Cancelar a consulta de ${consulta.paciente_nome} em ${formatarDataHora(consulta.data_hora)}?`
    );
    if (ok) alterar(consulta, { status: 'cancelada' }, 'Consulta cancelada.');
  }

  return (
    <section className="cartao">
      <h2>Todas as consultas</h2>
      <div className="filtro">
        {['todas', 'agendada', 'realizada', 'cancelada'].map((f) => (
          <button
            key={f}
            type="button"
            className={`botao ${filtro === f ? '' : 'botao-secundario'}`}
            onClick={() => setFiltro(f)}
          >
            {f === 'todas' ? 'Todas' : f[0].toUpperCase() + f.slice(1) + 's'}
          </button>
        ))}
      </div>

      {visiveis.length === 0 ? (
        <p className="vazio">Nenhuma consulta encontrada.</p>
      ) : (
        <table className="tabela">
          <thead>
            <tr>
              <th>Data e hora</th>
              <th>Paciente</th>
              <th>Médico</th>
              <th>Situação</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {visiveis.map((c) => (
              <tr key={c.id}>
                <td>{formatarDataHora(c.data_hora)}</td>
                <td>{c.paciente_nome}</td>
                <td>
                  {c.medico_nome}
                  {c.medico_especialidade && <><br /><small>{c.medico_especialidade}</small></>}
                </td>
                <td><StatusConsulta status={c.status} /></td>
                <td>
                  {c.status === 'agendada' && remarcando !== c.id && (
                    <div className="botoes-linha">
                      <button
                        type="button"
                        className="botao botao-secundario"
                        onClick={() => { setRemarcando(c.id); setNovaData(paraInput(c.data_hora)); }}
                      >
                        Remarcar
                      </button>
                      <button type="button" className="botao botao-perigo" disabled={ocupado} onClick={() => cancelar(c)}>
                        Cancelar
                      </button>
                    </div>
                  )}
                  {remarcando === c.id && (
                    <div className="botoes-linha">
                      <input
                        type="datetime-local"
                        value={novaData}
                        min={agoraParaInput()}
                        onChange={(e) => setNovaData(e.target.value)}
                        aria-label="Nova data e hora"
                      />
                      <button
                        type="button"
                        className="botao"
                        disabled={ocupado || !novaData}
                        onClick={() => alterar(c, { data_hora: novaData }, 'Consulta remarcada.')}
                      >
                        Salvar
                      </button>
                      <button type="button" className="botao botao-secundario" onClick={() => setRemarcando(null)}>
                        Voltar
                      </button>
                    </div>
                  )}
                  {aviso.id === c.id && <Aviso tipo={aviso.tipo}>{aviso.texto}</Aviso>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

/* ------------------------------------------------------------------ */

function AgendarConsulta({ pacientes, medicos, aoAgendar }) {
  const [form, setForm] = useState({ paciente_id: '', medico_id: '', data_hora: '' });
  const [aviso, setAviso] = useState({ tipo: 'erro', texto: '' });
  const [enviando, setEnviando] = useState(false);

  function mudar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }));
  }

  async function agendar(evento) {
    evento.preventDefault();
    setAviso({ tipo: 'erro', texto: '' });
    if (!form.paciente_id || !form.medico_id || !form.data_hora) {
      setAviso({ tipo: 'erro', texto: 'Escolha o paciente, o médico e a data e hora.' });
      return;
    }
    setEnviando(true);
    try {
      const { data } = await api.post('/consultas', {
        paciente_id: Number(form.paciente_id),
        medico_id: Number(form.medico_id),
        data_hora: form.data_hora,
      });
      await aoAgendar();
      setForm({ paciente_id: '', medico_id: '', data_hora: '' });
      setAviso({
        tipo: 'sucesso',
        texto: `Consulta agendada: ${data.consulta.paciente_nome} com ${data.consulta.medico_nome} em ${formatarDataHora(data.consulta.data_hora)}.`,
      });
    } catch (err) {
      setAviso({ tipo: 'erro', texto: mensagemDeErro(err) });
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className="cartao">
      <h2>Agendar consulta</h2>
      <form className="formulario" onSubmit={agendar} noValidate>
        <label>
          Paciente
          <select value={form.paciente_id} onChange={(e) => mudar('paciente_id', e.target.value)}>
            <option value="">Selecione...</option>
            {pacientes.map((p) => (
              <option key={p.id} value={p.id}>{p.nome}</option>
            ))}
          </select>
        </label>
        <label>
          Médico
          <select value={form.medico_id} onChange={(e) => mudar('medico_id', e.target.value)}>
            <option value="">Selecione...</option>
            {medicos.map((m) => (
              <option key={m.id} value={m.id}>
                {m.nome}{m.especialidade ? ` · ${m.especialidade}` : ''}
              </option>
            ))}
          </select>
        </label>
        <label>
          Data e hora
          <input
            type="datetime-local"
            value={form.data_hora}
            min={agoraParaInput()}
            onChange={(e) => mudar('data_hora', e.target.value)}
          />
        </label>
        <div className="acoes">
          <button type="submit" className="botao" disabled={enviando}>
            <FaCalendarPlus aria-hidden="true" /> {enviando ? 'Agendando...' : 'Agendar'}
          </button>
          <Aviso tipo={aviso.tipo}>{aviso.texto}</Aviso>
        </div>
      </form>
    </section>
  );
}

/* ------------------------------------------------------------------ */

const PACIENTE_VAZIO = { nome: '', email: '', senha: '', cpf: '', telefone: '' };

function CadastrarPaciente({ aoCadastrar }) {
  const [form, setForm] = useState(PACIENTE_VAZIO);
  const [aviso, setAviso] = useState({ tipo: 'erro', texto: '' });
  const [enviando, setEnviando] = useState(false);

  function mudar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }));
  }

  async function cadastrar(evento) {
    evento.preventDefault();
    setAviso({ tipo: 'erro', texto: '' });
    setEnviando(true);
    try {
      const { data } = await api.post('/auth/register', { ...form, perfil: 'paciente' });
      await aoCadastrar();
      setForm(PACIENTE_VAZIO);
      setAviso({ tipo: 'sucesso', texto: `Paciente ${data.usuario.nome} cadastrado(a). Já pode ser agendado(a).` });
    } catch (err) {
      setAviso({ tipo: 'erro', texto: mensagemDeErro(err) });
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className="cartao">
      <h2>Cadastrar paciente</h2>
      <form className="formulario" onSubmit={cadastrar} noValidate>
        <label>
          Nome completo
          <input value={form.nome} onChange={(e) => mudar('nome', e.target.value)} />
        </label>
        <label>
          E-mail
          <input type="email" value={form.email} onChange={(e) => mudar('email', e.target.value)} />
        </label>
        <label>
          Senha inicial (mín. 6 caracteres)
          <input type="password" value={form.senha} onChange={(e) => mudar('senha', e.target.value)} />
        </label>
        <label>
          CPF
          <input value={form.cpf} placeholder="000.000.000-00" onChange={(e) => mudar('cpf', e.target.value)} />
        </label>
        <label>
          Telefone
          <input value={form.telefone} placeholder="(83) 90000-0000" onChange={(e) => mudar('telefone', e.target.value)} />
        </label>
        <div className="acoes">
          <button type="submit" className="botao" disabled={enviando}>
            <FaUserPlus aria-hidden="true" /> {enviando ? 'Salvando...' : 'Cadastrar'}
          </button>
          <Aviso tipo={aviso.tipo}>{aviso.texto}</Aviso>
        </div>
      </form>
    </section>
  );
}
