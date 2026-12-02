import { useState } from "react";
import { useIdioma } from "@/hooks/useIdioma";
import { ControleDeTraducao } from "@/components/traducao/ControleDeTraducao";
import { useTraducao } from "@/hooks/useTraducao";
import { Trash2 } from "lucide-react";

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from "@/components/ui/alert-dialog";
import { Avatar, AvatarFallback, AvatarImage } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { iniciaisDoNome } from "@/utils/formatacao";
import { mencoesPresentes } from "@/lib/mencoes";
import { useSessao } from "@/hooks/useSessao";
import { urlArquivo } from "@/utils/arquivos";
import { formatarTempoRelativo } from "@/utils/formatacao";
import type { ComentarioCompleto, Mencao } from "@/types";
import { LinkAutor } from "@/components/perfil/LinkAutor";
import { DenunciarDialog } from "@/components/moderacao/DenunciarDialog";
import { CampoComMencoes } from "./CampoComMencoes";
import { TextoComMencoes } from "./TextoComMencoes";
import { useComentarios, useCriarComentario, useRemoverComentario } from "./hooks";

function LinhaComentario({
  comentario,
  postagemId,
  aoResponder,
}: {
  comentario: ComentarioCompleto;
  postagemId: string;
  aoResponder?: (comentario: ComentarioCompleto) => void;
}) {
  const { usuario } = useSessao();
  const { t, locale } = useIdioma();
  const autor = comentario.usuario ?? comentario.autor;
  const nomeDoAutor = autor?.nome ?? t("post.usuario");
  const remover = useRemoverComentario(postagemId);
  const podeExcluir = autor?.id === usuario?.id;
  const [denunciando, setDenunciando] = useState(false);
  const traducao = useTraducao({ comentario: comentario.comentario });

  return (
    <li>
      <div className="flex gap-3">
        <LinkAutor
          autorId={autor?.id}
          className="shrink-0 rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          ariaLabel={t("post.verPerfilDe", { nome: nomeDoAutor })}
        >
          <Avatar className="size-8">
            <AvatarImage src={urlArquivo(autor?.fotoPerfil)} alt="" />
            <AvatarFallback className="bg-primary-soft text-xs font-bold text-primary">
              {iniciaisDoNome(autor?.nome ?? t("post.usuario"))}
            </AvatarFallback>
          </Avatar>
        </LinkAutor>
        <div className="min-w-0 flex-1">
          <div className="rounded-xl bg-secondary px-3 py-2">
            <p className="text-sm font-bold">
              <LinkAutor autorId={autor?.id} className="hover:underline focus-visible:underline">
                {nomeDoAutor}
              </LinkAutor>
            </p>
            <p className="text-sm leading-relaxed">
              {/* Traduzido, o nome marcado pode ter mudado: aí mostra o texto traduzido como veio. */}
              {traducao.texto("comentario") === comentario.comentario ? (
                <TextoComMencoes texto={comentario.comentario} mencoes={comentario.mencoes} />
              ) : (
                traducao.texto("comentario")
              )}
            </p>
          </div>
          {comentario.comentario.trim() && <ControleDeTraducao traducao={traducao} conteudo="comentario" className="px-1" />}
          <div className="mt-1 flex items-center gap-3 px-1 text-xs text-muted-foreground">
            <span>{formatarTempoRelativo(comentario.criadoEm ?? comentario.criadoEm, locale)}</span>
            {aoResponder && (
              <button
                type="button"
                className="min-h-6 font-semibold hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-ring"
                onClick={() => aoResponder(comentario)}
              >
                {t("comentario.responder")}
              </button>
            )}
            {podeExcluir && (
              <AlertDialog>
                <AlertDialogTrigger asChild>
                  <button
                    type="button"
                    className="flex min-h-6 items-center gap-1 font-semibold text-destructive hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-ring"
                    aria-label={t("comentario.excluirRotulo")}
                  >
                    <Trash2 className="size-3.5" aria-hidden="true" /> {t("comentario.excluir")}
                  </button>
                </AlertDialogTrigger>
                <AlertDialogContent>
                  <AlertDialogHeader>
                    <AlertDialogTitle>{t("comentario.excluirTitulo")}</AlertDialogTitle>
                    <AlertDialogDescription>
                      {t("comentario.excluirTexto")}
                    </AlertDialogDescription>
                  </AlertDialogHeader>
                  <AlertDialogFooter>
                    <AlertDialogCancel className="min-h-11">{t("comentario.cancelar")}</AlertDialogCancel>
                    <AlertDialogAction
                      className="min-h-11 bg-destructive text-destructive-foreground hover:bg-destructive/90"
                      onClick={() => remover.mutate(comentario.id)}
                    >
                      {t("comentario.excluir")}
                    </AlertDialogAction>
                  </AlertDialogFooter>
                </AlertDialogContent>
              </AlertDialog>
            )}
            {usuario && !podeExcluir && (
              <button
                type="button"
                className="min-h-6 font-semibold text-muted-foreground hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-ring"
                onClick={() => setDenunciando(true)}
              >
                {t("comentario.denunciar")}
              </button>
            )}
          </div>

          {usuario && !podeExcluir && (
            <DenunciarDialog
              open={denunciando}
              onOpenChange={setDenunciando}
              entidadeTipo="comentario"
              entidadeId={comentario.id}
              nomeExibicao={autor?.nome}
              autorUsuarioId={autor?.id}
            />
          )}

          {comentario.respostas && comentario.respostas.length > 0 && (
            <ul className="mt-3 space-y-3 border-l border-border pl-4" aria-label={t("comentario.respostas")}>
              {comentario.respostas.map((resposta) => (
                <LinhaComentario key={resposta.id} comentario={resposta} postagemId={postagemId} />
              ))}
            </ul>
          )}
        </div>
      </div>
    </li>
  );
}

/** Lista de comentários (com respostas de 1 nível) e formulário de novo comentário/resposta. */
export function SecaoComentarios({ postagemId }: { postagemId: string }) {
  const { t } = useIdioma();
  const { usuario } = useSessao();
  const { data, isLoading, isError } = useComentarios(postagemId);
  const criar = useCriarComentario(postagemId);
  const [texto, setTexto] = useState("");
  const [mencoes, setMencoes] = useState<Mencao[]>([]);
  const [respondendoA, setRespondendoA] = useState<ComentarioCompleto | null>(null);

  function aoEnviar(evento: React.FormEvent) {
    evento.preventDefault();
    if (!texto.trim()) return;
    criar.mutate(
      { comentario: texto.trim(), comentarioPaiId: respondendoA?.id ?? null, mencoes: mencoesPresentes(texto, mencoes) },
      {
        onSuccess: () => {
          setTexto("");
          setMencoes([]);
          setRespondendoA(null);
        },
      },
    );
  }

  return (
    <div className="mt-4 border-t border-border pt-4">
      <form onSubmit={aoEnviar} aria-label={t("comentario.adicionar")} className="flex gap-3">
        <Avatar className="size-8 shrink-0">
          <AvatarImage src={urlArquivo(usuario?.fotoPerfil)} alt="" />
          <AvatarFallback className="bg-primary-soft text-xs font-bold text-primary">
            {iniciaisDoNome(usuario?.nome ?? t("cabecalho.visitante"))}
          </AvatarFallback>
        </Avatar>
        <div className="min-w-0 flex-1">
          {respondendoA && (
            <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
              {t("comentario.respondendoA", { nome: respondendoA.usuario?.nome ?? respondendoA.autor?.nome ?? "" })}
              <button
                type="button"
                className="font-semibold underline"
                onClick={() => setRespondendoA(null)}
              >
                {t("comentario.cancelarResposta")}
              </button>
            </p>
          )}
          <label htmlFor={`comentario-${postagemId}`} className="sr-only">
            {t("comentario.escreva")}
          </label>
          <CampoComMencoes
            id={`comentario-${postagemId}`}
            value={texto}
            onChange={setTexto}
            mencoes={mencoes}
            onMencoesChange={setMencoes}
            placeholder={t("comentario.placeholder")}
            className="min-h-10 resize-none"
          />
          <Button
            type="submit"
            size="sm"
            className="mt-2 min-h-9"
            disabled={!texto.trim() || criar.isPending}
          >
            {criar.isPending ? t("comentario.enviando") : respondendoA ? t("comentario.responder") : t("post.comentar")}
          </Button>
        </div>
      </form>

      {isLoading && <p className="mt-4 text-sm text-muted-foreground">{t("comentario.carregando")}</p>}
      {isError && <p className="mt-4 text-sm text-destructive">{t("comentario.erroCarregar")}</p>}
      {!isLoading && !isError && data && data.dados.length === 0 && (
        <p className="mt-4 text-sm text-muted-foreground">{t("comentario.vazio")}</p>
      )}

      {!isLoading && data && data.dados.length > 0 && (
        <ul className="mt-4 space-y-4">
          {data.dados.map((comentario) => (
            <LinhaComentario
              key={comentario.id}
              comentario={comentario}
              postagemId={postagemId}
              aoResponder={setRespondendoA}
            />
          ))}
        </ul>
      )}
    </div>
  );
}

export default SecaoComentarios;
