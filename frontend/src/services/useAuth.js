import { useSyncExternalStore } from 'react';
import { obterSessao, observarSessao } from './authSession';

export default function useAuth() {
  return useSyncExternalStore(observarSessao, obterSessao);
}
