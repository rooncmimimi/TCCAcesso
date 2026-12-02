import { useEffect, useId, useLayoutEffect, useRef, useState, type KeyboardEvent } from "react";
import { useQuery } from "@tanstack/react-query";

import { Avatar, AvatarFallback, AvatarImage } from "@/components/ui/avatar";
import { Textarea } from "@/components/ui/textarea";
import { adicionarMencao, inserirMencao, mencaoEmDigitacao, mencoesPresentes } from "@/lib/mencoes";
import { buscaService, type PerfilParaMarcar } from "@/services/publico.service";
import { iniciaisDoNome } from "@/utils/formatacao";
import { urlArquivo } from "@/utils/arquivos";
import { tx } from "@/i18n/frases";
import type { Mencao } from "@/types";

type Props = Omit<React.ComponentProps<typeof Textarea>, "value" | "onChange"> & {
  id: string;
  value: string;
  onChange: (texto: string) => void;
  mencoes: Mencao[];
  onMencoesChange: (mencoes: Mencao[]) => void;
};

/** Espera a pessoa parar de digitar um instante antes de buscar, para não consultar a cada letra. */
function useValorAtrasado(valor: string, ms = 200): string {
  const [atrasado, setAtrasado] = useState(valor);
  useEffect(() => {
    const id = window.setTimeout(() => setAtrasado(valor), ms);
    return () => window.clearTimeout(id);
  }, [valor, ms]);
  return atrasado;
}

/**
 * Caixa de texto em que "@" abre a lista de perfis para marcar (como no LinkedIn). O texto continua
 * puro ("@Nome"); a lista `mencoes` guarda quais nomes são links e vai junto com a publicação.
 *
 * Acessibilidade: a caixa de texto aponta para a lista (`aria-controls` e `aria-activedescendant`),
 * as setas escolhem, Enter ou Tab confirmam e Esc fecha sem perder o texto. A quantidade de perfis
 * achados é anunciada. Não usa `role="combobox"` porque o `<textarea>` não aceita esse papel.
 */
export function CampoComMencoes({ id, value, onChange, mencoes, onMencoesChange, className, ...resto }: Props) {
  const areaRef = useRef<HTMLTextAreaElement>(null);
  const idLista = useId();
  const [cursor, setCursor] = useState(0);
  const [fechado, setFechado] = useState(false);
  const [indiceAtivo, setIndiceAtivo] = useState(0);
  const cursorPendente = useRef<number | null>(null);

  const ativa = mencaoEmDigitacao(value, cursor, mencoes);
  const termo = useValorAtrasado(ativa?.termo.trim() ?? "");
  const aberta = Boolean(ativa) && !fechado && termo.length >= 1;

  const { data: perfis = [], isFetching } = useQuery({
    queryKey: ["mencoes", termo],
    queryFn: () => buscaService.perfisParaMarcar(termo),
    enabled: aberta,
    staleTime: 30_000,
  });
  // Perfis que a pessoa já marcou neste texto não precisam aparecer de novo.
  const opcoes = perfis.filter((p) => !mencoes.some((m) => m.usuarioId === p.id && value.includes(`@${m.nome}`)));
  const mostrandoLista = aberta && opcoes.length > 0;

  // Depois de inserir um nome, o cursor volta para logo depois dele (o React só devolve o texto no
  // render seguinte, por isso a posição espera aqui).
  useLayoutEffect(() => {
    if (cursorPendente.current !== null && areaRef.current) {
      areaRef.current.setSelectionRange(cursorPendente.current, cursorPendente.current);
      setCursor(cursorPendente.current);
      cursorPendente.current = null;
    }
  }, [value]);

  function aoDigitar(texto: string, posicao: number) {
    onChange(texto);
    setCursor(posicao);
    setFechado(false);
    setIndiceAtivo(0);
    // Quem apagou o "@Nome" do texto perde o link.
    const restantes = mencoesPresentes(texto, mencoes);
    if (restantes.length !== mencoes.length) onMencoesChange(restantes);
  }

  function escolher(perfil: PerfilParaMarcar) {
    if (!ativa) return;
    const { texto, cursor: novoCursor } = inserirMencao(value, ativa.inicio, cursor, perfil.nome);
    cursorPendente.current = novoCursor;
    onChange(texto);
    onMencoesChange(adicionarMencao(mencoes, { usuarioId: perfil.id, nome: perfil.nome }));
    setIndiceAtivo(0);
    areaRef.current?.focus();
  }

  function aoTeclar(evento: KeyboardEvent<HTMLTextAreaElement>) {
    if (!mostrandoLista) return;
    if (evento.key === "ArrowDown") {
      evento.preventDefault();
      setIndiceAtivo((i) => (i + 1) % opcoes.length);
    } else if (evento.key === "ArrowUp") {
      evento.preventDefault();
      setIndiceAtivo((i) => (i - 1 + opcoes.length) % opcoes.length);
    } else if (evento.key === "Enter" || evento.key === "Tab") {
      evento.preventDefault();
      escolher(opcoes[Math.min(indiceAtivo, opcoes.length - 1)]);
    } else if (evento.key === "Escape") {
      // Fecha só a lista; o Esc não deve fechar também um diálogo em volta.
      evento.preventDefault();
      evento.stopPropagation();
      setFechado(true);
    }
  }

  const idOpcao = (i: number) => `${idLista}-opcao-${i}`;

  return (
    <div className="relative">
      <Textarea
        {...resto}
        ref={areaRef}
        id={id}
        value={value}
        className={className}
        onChange={(e) => aoDigitar(e.target.value, e.target.selectionStart)}
        onKeyDown={aoTeclar}
        onKeyUp={(e) => setCursor(e.currentTarget.selectionStart)}
        onClick={(e) => setCursor(e.currentTarget.selectionStart)}
        onBlur={() => setFechado(true)}
        aria-autocomplete="list"
        aria-haspopup="listbox"
        aria-controls={mostrandoLista ? idLista : undefined}
        aria-activedescendant={mostrandoLista ? idOpcao(Math.min(indiceAtivo, opcoes.length - 1)) : undefined}
      />

      <p className="sr-only" role="status" aria-live="polite">
        {aberta && !isFetching
          ? opcoes.length > 0
            ? tx`${opcoes.length} perfis encontrados. Use as setas para escolher e Enter para marcar.`
            : tx("Nenhum perfil encontrado.")
          : ""}
      </p>

      {mostrandoLista && (
        <ul
          id={idLista}
          role="listbox"
          aria-label={tx("Perfis para marcar")}
          className="absolute left-0 right-0 z-30 mt-1 max-h-64 overflow-auto rounded-lg border border-border bg-popover p-1 text-popover-foreground shadow-lg"
        >
          {opcoes.map((perfil, i) => (
            <li
              key={perfil.id}
              id={idOpcao(i)}
              role="option"
              aria-selected={i === indiceAtivo}
              // `mousedown` e não `click`: o clique tiraria o foco da caixa antes de escolher.
              onMouseDown={(e) => {
                e.preventDefault();
                escolher(perfil);
              }}
              onMouseEnter={() => setIndiceAtivo(i)}
              className={`flex min-h-11 cursor-pointer items-center gap-3 rounded-md px-2 py-1.5 ${i === indiceAtivo ? "bg-primary-soft" : ""}`}
            >
              <Avatar className="size-8 shrink-0">
                <AvatarImage src={urlArquivo(perfil.fotoPerfil)} alt="" />
                <AvatarFallback className="bg-primary-soft text-xs font-bold text-primary">{iniciaisDoNome(perfil.nome)}</AvatarFallback>
              </Avatar>
              <span className="min-w-0">
                <span className="block truncate text-sm font-semibold">{perfil.nome}</span>
                <span className="block truncate text-xs text-muted-foreground">
                  {perfil.tipoUsuario === "empresa" ? tx("Empresa") : tx("Pessoa")}
                  {perfil.detalhe ? ` · ${perfil.detalhe}` : ""}
                </span>
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export default CampoComMencoes;
