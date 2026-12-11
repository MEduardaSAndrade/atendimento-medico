import { Navigate, Route, Routes } from 'react-router-dom';
import Login from './Login.jsx';
import RotaProtegida from './componentes/RotaProtegida.jsx';
import PainelSecretaria from './paginas/PainelSecretaria.jsx';
import PainelMedico from './paginas/PainelMedico.jsx';
import PainelPaciente from './paginas/PainelPaciente.jsx';
import { obterToken, obterUsuario, rotaDoPerfil } from './sessao';

/** Rota "/" e rotas desconhecidas: painel do perfil logado, ou login. */
function Inicio() {
  const usuario = obterUsuario();
  return <Navigate to={obterToken() && usuario ? rotaDoPerfil(usuario.perfil) : '/login'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        path="/secretaria"
        element={<RotaProtegida perfis={['secretaria']}><PainelSecretaria /></RotaProtegida>}
      />
      <Route
        path="/medico"
        element={<RotaProtegida perfis={['medico']}><PainelMedico /></RotaProtegida>}
      />
      <Route
        path="/paciente"
        element={<RotaProtegida perfis={['paciente']}><PainelPaciente /></RotaProtegida>}
      />
      <Route path="*" element={<Inicio />} />
    </Routes>
  );
}
