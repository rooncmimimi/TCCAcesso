import { useEffect, useRef, useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Loader2, Plus } from "lucide-react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { useIdioma } from "@/hooks/useIdioma";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { DicaDeCampoBotao } from "@/components/acessibilidade/DicaDeCampoBotao";
import { AvisoDeRascunho } from "@/components/acessibilidade/AvisoDeRascunho";
import { AvaliadorDeVagaPainel } from "@/components/vagas/AvaliadorDeVagaPainel";
import { SecaoAmbienteDaVaga } from "@/components/vagas/SecaoAmbienteDaVaga";
import { formularioVazio, payloadDoAmbiente, type FormularioDoAmbiente } from "@/lib/ambienteDaVagaForm";
import { lerDadosParaAvaliar } from "@/lib/dadosDoFormularioDaVaga";
import { useRascunhoDeFormulario } from "@/hooks/useRascunhoDeFormulario";
import { Textarea } from "@/components/ui/textarea";
import { Checkbox } from "@/components/ui/checkbox";
import { CidadeAutocomplete } from "@/components/CidadeAutocomplete";
import { extrairMensagemErro } from "@/services/api";
import { listarEmpresas } from "@/services/admin.service";
import vagasService from "@/services/vagas.service";
import type { PublicoAlvoVaga, RecursoAcessibilidadeVaga } from "@/types";
import {
  CONTRATOS,
  ICONE_RECURSO_ACESSIBILIDADE,
  MODALIDADES,
  PUBLICO_ALVO,
  RECURSOS_ACESSIBILIDADE,
  ROTULO_CONTRATO,
  ROTULO_PUBLICO_ALVO,
  ROTULO_RECURSO_ACESSIBILIDADE,
} from "./constantesVaga";

/** Os únicos campos deste formulário que entram no rascunho automático. */
const CAMPOS_DO_RASCUNHO = ["titulo", "descricao", "requisitos", "requisitosDesejaveis", "atividades", "etapasSelecao", "beneficios", "acessibilidade"] as const;

/**
 * Publicação real de vaga (POST /vagas). Os campos e limites espelham o validador do backend.
 *
 * Quem publica é a empresa autenticada, e a vaga nasce na empresa dela. Com `comoAdministrador`, o
 * mesmo formulário serve ao administrador, que não tem empresa: ele escolhe, entre as APROVADAS, a
 * que vai receber a vaga (`empresaId`). O servidor confere isso de novo — o seletor é conveniência,
 * não a regra. Dentro do painel de uma empresa, o administrador já escolheu a empresa
 * (`empresaFixa`): o seletor some e a vaga vai para ela.
 */
export function NovaVagaDialog({ comoAdministrador = false, empresaFixa }: { comoAdministrador?: boolean; empresaFixa?: string } = {}) {
  const escolheEmpresa = comoAdministrador && !empresaFixa;
  const { t } = useIdioma();
  const [aberto, setAberto] = useState(false);
  const [publicoAlvo, setPublicoAlvo] = useState<PublicoAlvoVaga>("pcd");
  const [recursosAcessibilidade, setRecursosAcessibilidade] = useState<RecursoAcessibilidadeVaga[]>([]);
  const [cidade, setCidade] = useState("");
  const [estado, setEstado] = useState("");
  const queryClient = useQueryClient();
  // Rascunho só dos textos da vaga (nada pessoal): ver `lib/rascunhoDeFormulario.ts`.
  const rascunho = useRascunhoDeFormulario({ chave: "vaga:nova", campos: CAMPOS_DO_RASCUNHO, ativo: aberto });
  const formRef = useRef<HTMLFormElement | null>(null);
  // Ambiente de trabalho e entrevista (Bloco 3): tudo opcional, começa em "não informado".
  const [ambiente, setAmbiente] = useState<FormularioDoAmbiente>(formularioVazio());

  // Cada "Nova vaga" começa em branco, mesmo que o diálogo já tenha sido aberto antes.
  useEffect(() => {
    if (aberto) {
      setCidade("");
      setEstado("");
      setAmbiente(formularioVazio());
    }
  }, [aberto]);

  // As empresas que podem receber vaga: só as aprovadas, porque vaga de empresa em outro estado não
  // aparece para ninguém. Só o administrador pergunta, e só quando o diálogo está aberto.
  const empresas = useQuery({
    queryKey: ["admin", "empresas-aprovadas"],
    queryFn: () => listarEmpresas({ status: "aprovada", limit: 100 }),
    enabled: escolheEmpresa && aberto,
  });

  const criar = useMutation({
    mutationFn: (payload: Record<string, unknown>) => vagasService.criar(payload),
    onSuccess: (vaga) => {
      toast.success(t("dashboard.novaVagaDialog.vagaPublicadaComSucesso", { var1: vaga.titulo }));
      rascunho.limpar();
      setAberto(false);
      void queryClient.invalidateQueries({ queryKey: ["minhas-vagas"] });
      void queryClient.invalidateQueries({ queryKey: ["metricas-empresa"] });
      void queryClient.invalidateQueries({ queryKey: ["vagas"] });
      void queryClient.invalidateQueries({ queryKey: ["admin", "vagas"] });
    },
    onError: (erro) => toast.error(extrairMensagemErro(erro, t("dashboard.novaVagaDialog.naoFoiPossivelPublicarAVaga"))),
  });

  function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const dados = new FormData(evento.currentTarget);
    const texto = (chave: string) => String(dados.get(chave) ?? "").trim();

    criar.mutate({
      // Só o administrador manda isto; para a conta de empresa o servidor ignora e usa a da sessão.
      ...(comoAdministrador ? { empresaId: empresaFixa ?? texto("empresaId") } : {}),
      titulo: texto("titulo"),
      descricao: texto("descricao"),
      requisitos: texto("requisitos") || null,
      beneficios: texto("beneficios") || null,
      salario: texto("salario") || null,
      modalidade: texto("modalidade"),
      contrato: texto("contrato"),
      cidade: texto("cidade") || null,
      estado: texto("estado").toUpperCase() || null,
      cargaHoraria: texto("cargaHoraria") || null,
      acessibilidade: texto("acessibilidade") || null,
      atividades: texto("atividades") || null,
      requisitosDesejaveis: texto("requisitosDesejaveis") || null,
      etapasSelecao: texto("etapasSelecao") || null,
      ...payloadDoAmbiente(ambiente),
      publicoAlvo,
      recursosAcessibilidade,
    });
  }

  function alternarRecurso(recurso: RecursoAcessibilidadeVaga, marcado: boolean) {
    setRecursosAcessibilidade((atuais) =>
      marcado ? [...atuais, recurso] : atuais.filter((r) => r !== recurso),
    );
  }

  return (
    <Dialog open={aberto} onOpenChange={setAberto}>
      <DialogTrigger asChild>
        <Button size="sm" className="min-h-11 gap-1">
          <Plus className="size-4" aria-hidden="true" /> {t("dashboard.novaVagaDialog.novaVaga")}
        </Button>
      </DialogTrigger>

      <DialogContent className="max-h-[85dvh] overflow-y-auto sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{t("dashboard.novaVagaDialog.publicarNovaVaga")}</DialogTitle>
          <DialogDescription>
            {t("dashboard.novaVagaDialog.descrevaAOportunidadeEOs")}
          </DialogDescription>
        </DialogHeader>

        <form
          ref={(el) => {
            formRef.current = el;
            rascunho.ref(el);
          }}
          onSubmit={enviar}
          className="space-y-4"
        >
          <AvisoDeRascunho rascunho={rascunho.rascunho} aoRestaurar={rascunho.restaurar} aoDescartar={rascunho.descartar} />

          {escolheEmpresa ? (
            <div className="space-y-2">
              <Label htmlFor="empresaId">{t("dashboard.novaVagaDialog.empresaDaVaga")}</Label>
              <select
                id="empresaId"
                name="empresaId"
                required
                defaultValue=""
                aria-describedby="empresaId-aviso"
                className="h-11 w-full rounded-md border border-input bg-background px-3 text-sm"
              >
                <option value="" disabled>
                  {empresas.isLoading ? t("dashboard.novaVagaDialog.carregandoEmpresas") : t("dashboard.novaVagaDialog.escolhaAEmpresa")}
                </option>
                {(empresas.data?.empresas ?? []).map((empresa) => (
                  <option key={empresa.id} value={empresa.id}>
                    {empresa.nomeFantasia || empresa.razaoSocial}
                  </option>
                ))}
              </select>
              <p id="empresaId-aviso" role={empresas.data && empresas.data.empresas.length === 0 ? "status" : undefined} className="text-xs text-muted-foreground">
                {empresas.data && empresas.data.empresas.length === 0
                  ? t("dashboard.novaVagaDialog.nenhumaEmpresaAprovada")
                  : t("dashboard.novaVagaDialog.avisoDoAdministrador")}
              </p>
            </div>
          ) : null}

          <div className="space-y-2">
            <Label htmlFor="titulo">{t("dashboard.novaVagaDialog.tituloDaVaga")}</Label>
            <Input id="titulo" name="titulo" required minLength={5} maxLength={200} />
          </div>

          <div className="space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-x-2">
              <Label htmlFor="descricao">{t("vagaDetalhe.descricao")}</Label>
              <DicaDeCampoBotao dica="vagaDescricao" nomeDoCampo={t("dashboard.novaVagaDialog.descricaoDaVaga")} />
            </div>
            <Textarea id="descricao" name="descricao" required minLength={20} rows={5} />
            <p className="text-xs text-muted-foreground">{t("dashboard.novaVagaDialog.minimoDe20Caracteres")}</p>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-x-2">
                <Label htmlFor="requisitos">{t("dashboard.novaVagaDialog.requisitosObrigatorios")}</Label>
                <DicaDeCampoBotao dica="vagaRequisitos" nomeDoCampo={t("vagaDetalhe.requisitos")} />
              </div>
              <Textarea id="requisitos" name="requisitos" rows={3} />
            </div>
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-x-2">
                <Label htmlFor="beneficios">{t("vagaDetalhe.beneficios")}</Label>
                <DicaDeCampoBotao dica="vagaBeneficios" nomeDoCampo={t("vagaDetalhe.beneficios")} />
              </div>
              <Textarea id="beneficios" name="beneficios" rows={3} />
            </div>
          </div>

          <div className="space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-x-2">
              <Label htmlFor="atividades">{t("dashboard.novaVagaDialog.atividadesUmaPorLinha")}</Label>
              <DicaDeCampoBotao dica="vagaAtividades" nomeDoCampo={t("dashboard.novaVagaDialog.atividades")} />
            </div>
            <Textarea id="atividades" name="atividades" rows={3} maxLength={4000} />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-x-2">
                <Label htmlFor="requisitosDesejaveis">{t("dashboard.novaVagaDialog.requisitosDesejaveis")}</Label>
                <DicaDeCampoBotao dica="vagaRequisitosDesejaveis" nomeDoCampo={t("dashboard.novaVagaDialog.requisitosDesejaveis")} />
              </div>
              <Textarea id="requisitosDesejaveis" name="requisitosDesejaveis" rows={3} maxLength={4000} />
            </div>
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-x-2">
                <Label htmlFor="etapasSelecao">{t("dashboard.novaVagaDialog.etapasDaSelecao")}</Label>
                <DicaDeCampoBotao dica="vagaEtapas" nomeDoCampo={t("dashboard.novaVagaDialog.etapasDaSelecao")} />
              </div>
              <Textarea id="etapasSelecao" name="etapasSelecao" rows={3} maxLength={4000} />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div className="space-y-2">
              <Label htmlFor="modalidade">{t("filtro.modalidade")}</Label>
              <select
                id="modalidade"
                name="modalidade"
                defaultValue="presencial"
                className="h-11 w-full rounded-md border border-input bg-background px-3 text-sm"
              >
                {MODALIDADES.map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="contrato">{t("dashboard.novaVagaDialog.contrato")}</Label>
              <select
                id="contrato"
                name="contrato"
                defaultValue="clt"
                className="h-11 w-full rounded-md border border-input bg-background px-3 text-sm"
              >
                {CONTRATOS.map((c) => (
                  <option key={c} value={c}>
                    {ROTULO_CONTRATO[c]}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="salario">{t("dashboard.novaVagaDialog.salarioR")}</Label>
              <Input id="salario" name="salario" inputMode="decimal" placeholder="2500.00" />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div className="space-y-2">
              <Label htmlFor="cidade">{t("filtro.cidade")}</Label>
              <CidadeAutocomplete
                id="cidade"
                name="cidade"
                value={cidade}
                onChange={setCidade}
                estado={estado}
                aria-label={t("filtro.cidade")}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="estado">{t("dashboard.novaVagaDialog.estadoUf")}</Label>
              <Input
                id="estado"
                name="estado"
                maxLength={2}
                placeholder="SP"
                value={estado}
                onChange={(e) => setEstado(e.target.value.toUpperCase())}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="cargaHoraria">{t("vagaDetalhe.cargaHoraria")}</Label>
              <Input id="cargaHoraria" name="cargaHoraria" placeholder={t("dashboard.novaVagaDialog.40hSemanais")} />
            </div>
          </div>

          <div className="space-y-2">
            <Label htmlFor="publicoAlvo">{t("filtro.publico")}</Label>
            <select
              id="publicoAlvo"
              value={publicoAlvo}
              onChange={(e) => setPublicoAlvo(e.target.value as PublicoAlvoVaga)}
              className="h-11 w-full rounded-md border border-input bg-background px-3 text-sm sm:max-w-sm"
            >
              {PUBLICO_ALVO.map((p) => (
                <option key={p} value={p}>
                  {ROTULO_PUBLICO_ALVO[p]}
                </option>
              ))}
            </select>
          </div>

          <fieldset className="space-y-2">
            <legend className="text-sm font-medium">{t("dashboard.novaVagaDialog.recursosDeAcessibilidadeDesta")}</legend>
            <div className="grid gap-2 sm:grid-cols-2">
              {RECURSOS_ACESSIBILIDADE.filter((r) => r !== "outro").map((recurso) => {
                const Icone = ICONE_RECURSO_ACESSIBILIDADE[recurso];
                const marcado = recursosAcessibilidade.includes(recurso);
                return (
                  <label
                    key={recurso}
                    className="flex min-h-11 items-center gap-2 rounded-md border border-input px-3 text-sm has-[:checked]:border-primary has-[:checked]:bg-primary-soft"
                  >
                    <Checkbox
                      checked={marcado}
                      onCheckedChange={(c) => alternarRecurso(recurso, Boolean(c))}
                    />
                    <Icone className="size-4 shrink-0 text-muted-foreground" aria-hidden="true" />
                    <span className="min-w-0 truncate">{ROTULO_RECURSO_ACESSIBILIDADE[recurso]}</span>
                  </label>
                );
              })}
            </div>
          </fieldset>

          <div className="space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-x-2">
              <Label htmlFor="acessibilidade">{t("vagaDetalhe.detalhesAcessibilidade")}</Label>
              <DicaDeCampoBotao dica="vagaAcessibilidade" nomeDoCampo={t("dashboard.novaVagaDialog.detalhesDeAcessibilidade")} />
            </div>
            <Textarea
              id="acessibilidade"
              name="acessibilidade"
              rows={3}
              placeholder={t("dashboard.novaVagaDialog.descrevaQualquerRecursoQueNao")}
            />
          </div>

          <details className="rounded-lg border border-border p-3">
            <summary className="min-h-11 cursor-pointer text-sm font-bold text-primary">{t("dashboard.novaVagaDialog.ambienteDeTrabalhoEEntrevista")}</summary>
            <div className="mt-3">
              <SecaoAmbienteDaVaga valor={ambiente} aoMudar={setAmbiente} />
            </div>
          </details>

          <AvaliadorDeVagaPainel obterDados={() => lerDadosParaAvaliar(formRef.current, { ambiente, recursos: recursosAcessibilidade })} />

          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => setAberto(false)}>
              {t("post.cancelar")}
            </Button>
            <Button type="submit" disabled={criar.isPending} className="min-h-11 gap-2">
              {criar.isPending && <Loader2 className="size-4 animate-spin" aria-hidden="true" />}
              {t("dashboard.novaVagaDialog.publicarVaga")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
