import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Loader2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardHeader, CardTitle } from "@/components/ui/card";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { empresasService } from "@/services/empresas.service";
import { NovaVagaDialog } from "@/components/dashboard/NovaVagaDialog";
import { VagaEmpresaCard } from "@/components/dashboard/VagaEmpresaCard";
import { ROTULO_STATUS_VAGA } from "@/components/dashboard/constantesVaga";
import type { StatusVaga, Vaga } from "@/types";
import { useIdioma } from "@/hooks/useIdioma";
import { tx } from "@/i18n/frases";

/** Lista paginada de vagas de um status, com card de gestão para cada uma. */
function ListaVagasPorStatus({
  status,
  vagaSelecionada,
  onSelecionar,
  empresaId,
}: {
  status: StatusVaga;
  vagaSelecionada: string | null;
  onSelecionar: (vaga: Vaga) => void;
  empresaId?: string;
}) {
  const { t } = useIdioma();
  const [pagina, setPagina] = useState(1);

  const { data, isLoading, isError, refetch } = useQuery({
    // A chave da empresa só entra quando é o administrador: a da própria empresa não muda.
    queryKey: empresaId ? ["minhas-vagas", status, pagina, empresaId] : ["minhas-vagas", status, pagina],
    queryFn: () => empresasService.vagasDaEmpresa({ status, page: pagina, limit: 5, ...(empresaId ? { empresaId } : {}) }),
  });

  if (isLoading) {
    return (
      <div role="status" aria-live="polite" className="flex items-center gap-2 py-6 text-muted-foreground">
        <Loader2 className="size-5 animate-spin" aria-hidden="true" /> {t("dashboard.minhasVagas.carregandoVagas")}
      </div>
    );
  }

  if (isError) {
    return (
      <div role="alert" className="space-y-2 py-4 text-sm text-destructive">
        <p>{t("dashboard.minhasVagas.naoFoiPossivelCarregarSuas")}</p>
        <Button variant="outline" size="sm" onClick={() => refetch()}>
          {t("raiz.tentarNovamente")}
        </Button>
      </div>
    );
  }

  if (!data || data.dados.length === 0) {
    const mensagem: Record<StatusVaga, string> = {
      aberta: t("dashboard.minhasVagas.voceAindaNaoTemVagasAtivas"),
      pausada: t("dashboard.minhasVagas.nenhumaVagaArquivadaPorAqui"),
      encerrada: t("dashboard.minhasVagas.nenhumaVagaEncerradaPorAqui"),
    };
    return <p className="py-6 text-sm text-muted-foreground">{mensagem[status]}</p>;
  }

  return (
    <>
      <ul className="space-y-3">
        {data.dados.map((vaga) => (
          <li key={vaga.id}>
            <VagaEmpresaCard vaga={vaga} selecionada={vagaSelecionada === vaga.id} onVerCandidaturas={onSelecionar} semCandidaturas={Boolean(empresaId)} />
          </li>
        ))}
      </ul>
      {data.totalPaginas > 1 ? (
        <div className="mt-4 flex justify-between gap-2">
          <Button variant="outline" size="sm" disabled={pagina <= 1} onClick={() => setPagina((p) => Math.max(1, p - 1))}>
            {t("vagas.paginaAnterior")}
          </Button>
          <span className="self-center text-sm text-muted-foreground">
            {tx`Página ${data.pagina} de ${data.totalPaginas}`}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={pagina >= data.totalPaginas}
            onClick={() => setPagina((p) => p + 1)}
          >
            {t("vagas.proximaPagina")}
          </Button>
        </div>
      ) : null}
    </>
  );
}

/** Gestão das vagas da empresa: ativas, arquivadas e encerradas, com ações por vaga. */
export function MinhasVagas({
  vagaSelecionada,
  onSelecionar,
  empresaId,
}: {
  vagaSelecionada: string | null;
  onSelecionar: (vaga: Vaga) => void;
  /** Só o administrador usa: as vagas desta empresa, e a vaga nova vai para ela. */
  empresaId?: string;
}) {
  const { t } = useIdioma();
  return (
    <Card className="shadow-none">
      <CardHeader className="flex flex-row items-center justify-between gap-3 space-y-0">
        <CardTitle className="text-lg">{empresaId ? tx("Vagas da empresa") : t("dashboard.minhasVagas.minhasVagas")}</CardTitle>
        <NovaVagaDialog comoAdministrador={Boolean(empresaId)} empresaFixa={empresaId} />
      </CardHeader>
      <Tabs defaultValue="aberta" className="px-6 pb-6">
        <TabsList>
          <TabsTrigger value="aberta">{ROTULO_STATUS_VAGA.aberta}</TabsTrigger>
          <TabsTrigger value="pausada">{ROTULO_STATUS_VAGA.pausada}</TabsTrigger>
          <TabsTrigger value="encerrada">{ROTULO_STATUS_VAGA.encerrada}</TabsTrigger>
        </TabsList>
        <TabsContent value="aberta">
          <ListaVagasPorStatus status="aberta" vagaSelecionada={vagaSelecionada} onSelecionar={onSelecionar} empresaId={empresaId} />
        </TabsContent>
        <TabsContent value="pausada">
          <ListaVagasPorStatus status="pausada" vagaSelecionada={vagaSelecionada} onSelecionar={onSelecionar} empresaId={empresaId} />
        </TabsContent>
        <TabsContent value="encerrada">
          <ListaVagasPorStatus status="encerrada" vagaSelecionada={vagaSelecionada} onSelecionar={onSelecionar} empresaId={empresaId} />
        </TabsContent>
      </Tabs>
    </Card>
  );
}
