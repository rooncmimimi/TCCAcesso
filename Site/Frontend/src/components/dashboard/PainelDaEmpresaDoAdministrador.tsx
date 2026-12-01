import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Briefcase, ClipboardList, Loader2, ShieldCheck, Users } from "lucide-react";

import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { MetricaCard } from "@/components/dashboard/MetricaCard";
import { MinhasVagas } from "@/components/dashboard/MinhasVagas";
import { useIdioma } from "@/hooks/useIdioma";
import { tx } from "@/i18n/frases";
import { listarEmpresas } from "@/services/admin.service";
import { dashboardService } from "@/services/dashboard.service";
import { rotuloDoValor } from "@/utils/rotulos";

/**
 * O painel de indicadores da empresa, visto pelo administrador. Ele escolhe uma empresa APROVADA e
 * passa a ter, para ela, o que a própria empresa tem: os números, a lista de vagas, o botão de nova
 * vaga e, em cada vaga, editar, mudar a situação, enviar o vídeo em Libras e excluir.
 *
 * Quem se candidatou NÃO aparece aqui: o administrador vê só o número de candidaturas. As candidaturas
 * têm adaptações e outros dados da pessoa, que são da empresa e do candidato.
 */
export function PainelDaEmpresaDoAdministrador() {
  const { t } = useIdioma();
  const [escolhida, setEscolhida] = useState("");

  const empresas = useQuery({
    queryKey: ["admin", "empresas-aprovadas"],
    queryFn: () => listarEmpresas({ status: "aprovada", limit: 100 }),
  });
  const lista = empresas.data?.empresas ?? [];
  // Com uma empresa só, não há o que escolher.
  const empresaId = escolhida || (lista.length === 1 ? lista[0].id : "");

  const metricas = useQuery({
    queryKey: ["metricas-empresa", empresaId],
    queryFn: () => dashboardService.empresa(empresaId),
    enabled: Boolean(empresaId),
  });

  const porStatus = metricas.data?.candidaturasPorStatus ?? {};
  const resumoTextual = Object.entries(porStatus)
    .map(([status, total]) => `${rotuloDoValor(status)}: ${total}`)
    .join(", ");

  return (
    <>
      <h1 className="text-3xl font-extrabold">{t("cabecalho.painelIndicadores")}</h1>
      <p className="mt-2 text-muted-foreground">
        {tx("Escolha uma empresa para ver os números dela e criar, editar e acompanhar as vagas em nome dela.")}
      </p>

      <div className="mt-6 max-w-md space-y-2">
        <Label htmlFor="empresa-do-painel">{tx("Empresa")}</Label>
        <select
          id="empresa-do-painel"
          value={empresaId}
          onChange={(evento) => setEscolhida(evento.target.value)}
          aria-describedby="empresa-do-painel-aviso"
          className="h-11 w-full rounded-md border border-input bg-background px-3 text-sm"
        >
          <option value="" disabled>
            {empresas.isLoading ? t("dashboard.novaVagaDialog.carregandoEmpresas") : t("dashboard.novaVagaDialog.escolhaAEmpresa")}
          </option>
          {lista.map((empresa) => (
            <option key={empresa.id} value={empresa.id}>
              {empresa.nomeFantasia || empresa.razaoSocial}
            </option>
          ))}
        </select>
        <p id="empresa-do-painel-aviso" role={empresas.data && lista.length === 0 ? "status" : undefined} className="text-xs text-muted-foreground">
          {empresas.data && lista.length === 0
            ? t("dashboard.novaVagaDialog.nenhumaEmpresaAprovada")
            : tx("Só aparecem empresas aprovadas: vaga de empresa em outra situação não aparece para ninguém.")}
        </p>
      </div>

      {empresas.isError ? (
        <p role="alert" className="mt-6 text-sm text-destructive">
          {tx("Não foi possível carregar as empresas.")}{" "}
          <Button variant="outline" size="sm" onClick={() => void empresas.refetch()}>
            {t("raiz.tentarNovamente")}
          </Button>
        </p>
      ) : null}

      {empresaId ? (
        <>
          {metricas.isLoading ? (
            <div role="status" aria-live="polite" className="mt-8 flex items-center gap-2 text-muted-foreground">
              <Loader2 className="size-5 animate-spin" aria-hidden="true" /> {t("dashboard.candidato.carregandoSuasMetricas")}
            </div>
          ) : metricas.isError ? (
            <div role="alert" className="mt-8 space-y-2 text-sm text-destructive">
              <p>{t("dashboard.empresa.naoFoiPossivelCarregarSuas")}</p>
              <Button variant="outline" size="sm" onClick={() => void metricas.refetch()}>
                {t("raiz.tentarNovamente")}
              </Button>
            </div>
          ) : (
            <>
              <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <MetricaCard titulo={t("dashboard.empresa.vagasPublicadas")} valor={metricas.data?.vagas ?? 0} icon={Briefcase} />
                <MetricaCard titulo={t("dashboard.empresa.vagasAbertas")} valor={metricas.data?.vagasAbertas ?? 0} icon={ClipboardList} />
                <MetricaCard titulo={t("dashboard.empresa.candidaturasRecebidas")} valor={metricas.data?.candidaturas ?? 0} icon={ClipboardList} />
                <MetricaCard titulo={t("dashboard.empresa.seguidores")} valor={metricas.data?.seguidores ?? 0} icon={Users} />
              </div>
              {resumoTextual ? (
                <p className="mt-4 text-sm text-muted-foreground">{t("dashboard.empresa.resumoPorStatus", { resumo: resumoTextual })}</p>
              ) : null}
            </>
          )}

          <p className="mt-4 flex items-start gap-2 rounded-lg border border-dashed p-3 text-sm text-muted-foreground">
            <ShieldCheck className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
            {tx("Por privacidade, o administrador vê só os números das candidaturas, não quem se candidatou.")}
          </p>

          <div className="mt-8">
            <MinhasVagas vagaSelecionada={null} onSelecionar={() => undefined} empresaId={empresaId} />
          </div>
        </>
      ) : null}
    </>
  );
}
