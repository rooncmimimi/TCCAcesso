import { useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Eye, MessageSquare, Search, Trash2 } from "lucide-react";
import type { AxiosError } from "axios";

import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { useIdioma } from "@/hooks/useIdioma";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ConfirmarAcaoDialog } from "@/components/admin/ConfirmarAcaoDialog";
import { PaginacaoTabela } from "@/components/admin/PaginacaoTabela";
import { DetalheComentarioSheet } from "@/components/admin/DetalheComentarioSheet";
import { extrairMensagemErro } from "@/services/api";
import { listarComentarios, removerComentario, type ComentarioAdmin } from "@/services/admin.service";
import { ListaCarregando, ListaComErro, ListaVazia } from "@/components/ui/estados-de-lista";
import { tx } from "@/i18n/frases";

type RespostaLista = Awaited<ReturnType<typeof listarComentarios>>;

function removerDaResposta(atual: RespostaLista | undefined, id: string): RespostaLista | undefined {
  if (!atual) return atual;
  const restantes = atual.comentarios.filter((comentario) => comentario.id !== id);
  return { ...atual, comentarios: restantes, itens: restantes, total: Math.max(atual.total - 1, 0) } as RespostaLista;
}

/** Comentários para moderação, com busca por texto, paginação e remoção. */
export function ComentariosTabela() {
  const { t } = useIdioma();
  const queryClient = useQueryClient();
  const [pagina, setPagina] = useState(1);
  const [busca, setBusca] = useState("");
  const [termoAplicado, setTermoAplicado] = useState("");
  const [alvo, setAlvo] = useState<ComentarioAdmin | null>(null);
  const [detalhe, setDetalhe] = useState<ComentarioAdmin | null>(null);

  const chaveConsulta = ["admin", "comentarios", pagina, termoAplicado] as const;

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: chaveConsulta,
    queryFn: () => listarComentarios({ page: pagina, limit: 10, q: termoAplicado || undefined }),
  });

  const remover = useMutation({
    mutationFn: (id: string) => removerComentario(id),
    onMutate: async (id) => {
      await queryClient.cancelQueries({ queryKey: chaveConsulta });
      const anterior = queryClient.getQueryData<RespostaLista>(chaveConsulta);
      queryClient.setQueryData<RespostaLista>(chaveConsulta, (atual) => removerDaResposta(atual, id));
      return { anterior };
    },
    onSuccess: () => toast.success(t("admin.comentariosTabela.comentarioRemovido")),
    onError: (erro, _id, contexto) => {
      const status = (erro as AxiosError)?.response?.status;

      if (status === 409 || status === 404) {
        toast.info(status === 409 ? tx("Este comentário já havia sido removido.") : t("admin.comentariosTabela.esteComentarioNaoExisteMais"));
        return;
      }

      if (contexto?.anterior) {
        queryClient.setQueryData(chaveConsulta, contexto.anterior);
      }
      toast.error(extrairMensagemErro(erro, t("admin.comentariosTabela.naoFoiPossivelRemoverO")));
    },
    onSettled: () => {
      setAlvo(null);
      const atual = queryClient.getQueryData<RespostaLista>(chaveConsulta);
      if (atual && atual.comentarios.length === 0 && pagina > 1) {
        setPagina((p) => Math.max(p - 1, 1));
      }
      void queryClient.invalidateQueries({ queryKey: ["admin", "comentarios"] });
    },
  });

  function buscar(evento: FormEvent) {
    evento.preventDefault();
    setPagina(1);
    setTermoAplicado(busca.trim());
  }

  const comentarios = data?.comentarios ?? [];

  if (isLoading) {
    return (
      <ListaCarregando rotulo={t("admin.comentariosTabela.carregandoOsComentarios")} linhas={5} />
    );
  }

  if (isError) {
    return (
      <ListaComErro mensagem={t("comentario.erroCarregar")} aoTentarDeNovo={() => refetch()} />
    );
  }

  return (
    <div>
      <form className="flex flex-wrap items-end gap-3 p-4" onSubmit={buscar}>
        <div className="min-w-56">
          <Label htmlFor="filtro-comentarios">{t("admin.comentariosTabela.buscarPorConteudo")}</Label>
          <Input
            id="filtro-comentarios"
            value={busca}
            onChange={(evento) => setBusca(evento.target.value)}
            placeholder={t("admin.comentariosTabela.exPalavraNoComentario")}
            className="mt-1 h-11"
          />
        </div>
        <Button type="submit" className="min-h-11 gap-1.5">
          <Search className="size-4" aria-hidden="true" /> {t("filtro.buscar")}
        </Button>
      </form>

      {comentarios.length === 0 ? (
        <ListaVazia icone={MessageSquare} mensagem={t("admin.comentariosTabela.nenhumComentarioEncontrado")} />
      ) : (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t("admin.comentariosTabela.autor")}</TableHead>
                <TableHead>{t("admin.comentariosTabela.comentario")}</TableHead>
                <TableHead className="text-right">{t("admin.comentariosTabela.acoes")}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {comentarios.map((comentario) => (
                <TableRow key={comentario.id}>
                  <TableCell className="font-medium">{comentario.usuario?.nome ?? "—"}</TableCell>
                  <TableCell className="max-w-96 truncate">{comentario.comentario}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-2">
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => setDetalhe(comentario)}
                        aria-label={t("admin.comentariosTabela.verDetalhesDoComentarioDe", { var1: comentario.usuario?.nome ?? t("admin.comentariosTabela.usuario") })}
                      >
                        <Eye className="size-4" aria-hidden="true" /> {t("admin.comentariosTabela.verDetalhes")}
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        className="text-destructive hover:text-destructive"
                        onClick={() => setAlvo(comentario)}
                        aria-label={t("admin.comentariosTabela.removerComentario")}
                      >
                        <Trash2 className="size-4" aria-hidden="true" /> {t("acessibilidade.paineisDeAjuda.remover")}
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <PaginacaoTabela
            pagina={data?.pagina ?? 1}
            totalPaginas={data?.totalPaginas ?? 1}
            total={data?.total ?? 0}
            onPaginaChange={setPagina}
          />
        </>
      )}

      <DetalheComentarioSheet
        comentario={detalhe}
        open={Boolean(detalhe)}
        onOpenChange={(aberto) => !aberto && setDetalhe(null)}
      />

      <ConfirmarAcaoDialog
        open={Boolean(alvo)}
        onOpenChange={(aberto) => !aberto && setAlvo(null)}
        titulo={t("admin.comentariosTabela.removerComentario")}
        descricao={t("comentario.excluirTexto")}
        textoConfirmar={t("admin.comentariosTabela.remover")}
        destrutivo
        carregando={remover.isPending}
        onConfirmar={() => alvo && remover.mutate(alvo.id)}
      />
    </div>
  );
}
