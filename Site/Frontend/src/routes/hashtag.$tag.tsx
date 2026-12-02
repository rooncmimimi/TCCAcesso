import { createFileRoute, Link } from "@tanstack/react-router";
import { ArrowLeft } from "lucide-react";

import { EstruturaApp } from "@/layouts/EstruturaApp";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { PostagemCard } from "@/components/feed/PostagemCard";
import { useFeedInfinito } from "@/components/feed/hooks";
import { GuardaAcesso } from "@/components/GuardaAcesso";
import { useIdioma } from "@/hooks/useIdioma";
import { tx } from "@/i18n/frases";

export const Route = createFileRoute("/hashtag/$tag")({
  head: ({ params }) => ({
    meta: [{ title: `#${params.tag} · ACESSO` }, { name: "robots", content: "noindex" }],
  }),
  component: () => (
    <GuardaAcesso tipos={["candidato", "empresa", "administrador"]}>
      <PaginaDeHashtag />
    </GuardaAcesso>
  ),
});

/** As publicações que usam uma hashtag: o destino do clique em "#tag" no texto de uma publicação. */
function PaginaDeHashtag() {
  const { t } = useIdioma();
  const { tag } = Route.useParams();
  const { data, isLoading, isError, refetch, fetchNextPage, hasNextPage, isFetchingNextPage } = useFeedInfinito({
    hashtag: tag,
    limit: 10,
  });

  const postagens = data?.pages.flatMap((pagina) => pagina.dados) ?? [];
  const total = data?.pages[0]?.total;

  return (
    <EstruturaApp>
      <Link
        to="/feed"
        className="inline-flex min-h-11 items-center gap-2 text-sm font-medium text-muted-foreground hover:text-foreground"
      >
        <ArrowLeft className="size-4" aria-hidden="true" /> {t("postagempostagemId.voltarParaOFeed")}
      </Link>

      <h1 className="mt-2 break-words text-2xl font-bold text-primary">#{tag}</h1>
      {typeof total === "number" && !isLoading && !isError && (
        <p className="mt-1 text-sm text-muted-foreground" aria-live="polite">
          {total === 1 ? tx("1 publicação") : tx`${total} publicações`}
        </p>
      )}

      <div className="mt-4 space-y-4">
        {isLoading && [1, 2, 3].map((n) => <Skeleton key={n} className="h-40 w-full rounded-xl" />)}

        {isError && (
          <div role="alert" className="space-y-3 rounded-xl border border-destructive/40 p-6">
            <p className="text-sm">{t("feed.erroCarregar")}</p>
            <Button variant="outline" onClick={() => refetch()}>
              {t("raiz.tentarNovamente")}
            </Button>
          </div>
        )}

        {!isLoading && !isError && postagens.length === 0 && (
          <Card>
            <CardContent className="p-6 text-center text-sm text-muted-foreground">
              {tx("Nenhuma publicação com esta hashtag.")}
            </CardContent>
          </Card>
        )}

        {postagens.length > 0 && (
          <ul className="space-y-4">
            {postagens.map((postagem) => (
              <li key={postagem.id}>
                <PostagemCard postagem={postagem} />
              </li>
            ))}
          </ul>
        )}

        {hasNextPage && (
          <div className="flex justify-center pt-2">
            <Button variant="outline" className="min-h-11" onClick={() => fetchNextPage()} disabled={isFetchingNextPage}>
              {isFetchingNextPage ? t("feed.carregando") : t("feed.carregarMais")}
            </Button>
          </div>
        )}
      </div>
    </EstruturaApp>
  );
}
