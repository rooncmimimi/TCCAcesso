import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { BadgeCheck, Building2, Globe, Loader2, MapPin, Pencil, Users } from "lucide-react";

import { EstruturaApp } from "@/layouts/EstruturaApp";
import { Avatar, AvatarFallback, AvatarImage } from "@/components/ui/avatar";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { StatusBadge } from "@/components/StatusBadge";
import { useSessao } from "@/hooks/useSessao";
import { empresasService, seguidoresService } from "@/services/empresas.service";
import { urlArquivo } from "@/utils/arquivos";
import { EditarEmpresaDialog } from "./EditarEmpresaDialog";
import { SeguirButton } from "./SeguirButton";
import { EnviarMensagemButton } from "./EnviarMensagemButton";
import { BloquearUsuarioMenu } from "./BloquearUsuarioMenu";
import { AvisoAprovacaoEmpresa } from "./AvisoAprovacaoEmpresa";
import { LinhaDoTempoUsuario } from "./LinhaDoTempoUsuario";
import { useIdioma } from "@/hooks/useIdioma";
import type { ChaveBase } from "@/i18n/dicionarios";
import { rotuloDoValor } from "@/utils/rotulos";

/**
 * Perfil empresarial: dados, vagas abertas, publicações e seguidores da empresa.
 *
 * Sem `usuarioId`: perfil da própria empresa autenticada, editável.
 * Com `usuarioId` de outra empresa: modo leitura pública, com botão de seguir.
 */
export function PerfilEmpresa({ usuarioId }: { usuarioId?: string } = {}) {
  const { t } = useIdioma();
  const { usuario } = useSessao();

  const proprioPerfil = !usuarioId || usuarioId === usuario?.id;

  const { data: minhaEmpresa, isLoading: carregandoMinhaEmpresa, isError: erroMinhaEmpresa } = useQuery({
    queryKey: ["minha-empresa"],
    queryFn: () => empresasService.minhaEmpresa(),
    enabled: proprioPerfil && Boolean(usuario),
  });

  const { data: empresaAlheia, isLoading: carregandoEmpresaAlheia, isError: erroEmpresaAlheia } = useQuery({
    queryKey: ["perfil-publico-empresa", usuarioId],
    queryFn: () => empresasService.porUsuario(usuarioId as string),
    enabled: !proprioPerfil && Boolean(usuarioId),
    retry: false,
  });

  const empresa = proprioPerfil ? minhaEmpresa : empresaAlheia;
  const carregando = proprioPerfil ? carregandoMinhaEmpresa : carregandoEmpresaAlheia;
  const temErro = proprioPerfil ? erroMinhaEmpresa : erroEmpresaAlheia;

  const aprovada = empresa?.statusAprovacao === "aprovada";

  // Mesmo recurso do dashboard (`MinhasVagas.tsx`, chave `["minhas-vagas", status, pagina]`), numa
  // prévia menor e sem filtro de status. Fica sob o mesmo prefixo para criar, editar ou excluir uma
  // vaga (que invalidam `["minhas-vagas"]`) também atualizar esta lista.
  const { data: vagasProprias, isLoading: carregandoVagasProprias } = useQuery({
    queryKey: ["minhas-vagas", "perfil"],
    queryFn: () => empresasService.vagasDaEmpresa({ limit: 10 }),
    enabled: proprioPerfil && aprovada,
  });

  const { data: resumo } = useQuery({
    queryKey: ["resumo-empresa", empresa?.id],
    queryFn: () => seguidoresService.resumoEmpresa(empresa!.id),
    enabled: Boolean(empresa?.id) && aprovada,
  });

  if (carregando) {
    return (
      <EstruturaApp>
        <div role="status" aria-live="polite" className="flex items-center gap-2 py-10 text-muted-foreground">
          <Loader2 className="size-5 animate-spin" aria-hidden="true" /> {t("perfil.perfilEmpresa.carregandoPerfilDaEmpresa")}
        </div>
      </EstruturaApp>
    );
  }

  if (temErro || !empresa) {
    return (
      <EstruturaApp>
        <div role="alert" className="py-10 text-sm text-destructive">
          {proprioPerfil
            ? t("dashboard.empresa.naoFoiPossivelCarregarOsDados")
            : t("perfil.perfilEmpresa.estePerfilNaoEstaDisponivel")}
        </div>
      </EstruturaApp>
    );
  }

  if (!aprovada) {
    if (!proprioPerfil) {
      // Empresa pendente/reprovada não tem perfil público: não há o que mostrar a terceiros.
      return (
        <EstruturaApp>
          <div role="alert" className="py-10 text-center text-sm text-muted-foreground">
            {t("perfil.perfilEmpresa.estePerfilNaoEstaDisponivel")}
          </div>
        </EstruturaApp>
      );
    }
    return (
      <EstruturaApp>
        <AvisoAprovacaoEmpresa empresa={empresa} />
      </EstruturaApp>
    );
  }

  const nome = empresa.nomeFantasia || empresa.razaoSocial;
  const local = [empresa.cidade, empresa.estado].filter(Boolean).join(" - ");
  const vagas = proprioPerfil ? vagasProprias?.dados : empresa.vagas;
  const carregandoVagas = proprioPerfil && carregandoVagasProprias;

  return (
    <EstruturaApp>
      <Card className="overflow-hidden shadow-card">
        <div
          aria-hidden="true"
          className="h-32 w-full bg-primary bg-cover bg-center sm:h-40"
          style={empresa.capa ? { backgroundImage: `url(${urlArquivo(empresa.capa)})` } : undefined}
        />
        <CardContent className="p-5 sm:p-6">
          <div className="-mt-16 grid grid-cols-[minmax(0,1fr)_auto] items-end gap-4">
            <Avatar className="size-24 border-4 border-card">
              <AvatarImage src={urlArquivo(empresa.logo)} alt="" />
              <AvatarFallback className="bg-primary-soft text-2xl font-bold text-primary">
                <Building2 className="size-8" aria-hidden="true" />
              </AvatarFallback>
            </Avatar>

            {proprioPerfil ? (
              <EditarEmpresaDialog empresa={empresa}>
                <Button variant="outline" className="min-h-11 shrink-0">
                  <Pencil aria-hidden="true" /> {t("perfil.editarEmpresaDialog.editarPerfilDaEmpresa")}
                </Button>
              </EditarEmpresaDialog>
            ) : (
              <div className="flex shrink-0 flex-wrap justify-end gap-2">
                <EnviarMensagemButton alvoId={empresa.usuarioId ?? ""} />
                <SeguirButton
                  alvoId={empresa.id}
                  tipo="empresa"
                  chaveResumo={["resumo-empresa", empresa.id]}
                />
                <BloquearUsuarioMenu
                  alvoUsuarioId={empresa.usuarioId ?? ""}
                  nome={nome}
                  denunciaEntidadeTipo="empresa"
                  denunciaEntidadeId={empresa.id}
                />
              </div>
            )}
          </div>

          <div className="mt-4 flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-extrabold">{nome}</h1>
            <StatusBadge tom="sucesso">{t("perfil.perfilEmpresa.aprovada")}</StatusBadge>
            {empresa.empresaVerificada && (
              <span
                className="inline-flex items-center gap-1 text-primary"
                title={t("vaga.empresaVerificadaTitulo")}
              >
                <BadgeCheck className="size-5" aria-hidden="true" />
                <span className="sr-only">{t("vaga.empresaVerificada")}</span>
              </span>
            )}
          </div>
          <p className="text-muted-foreground">{empresa.razaoSocial}</p>

          <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-sm text-muted-foreground">
            {empresa.setor ? <span>{empresa.setor}</span> : null}
            {local ? (
              <span className="flex items-center gap-1">
                <MapPin className="size-4" aria-hidden="true" /> {local}
              </span>
            ) : null}
            {empresa.site ? (
              <a
                href={empresa.site}
                target="_blank"
                rel="noreferrer noopener"
                className="flex items-center gap-1 font-medium text-primary hover:underline"
              >
                <Globe className="size-4" aria-hidden="true" /> {t("perfil.editarEmpresaDialog.site")}
              </a>
            ) : null}
            <span className="flex items-center gap-1">
              <Users className="size-4" aria-hidden="true" /> {resumo?.totalSeguidores ?? 0}{" "}
              {t("perfil.seguidores", { n: resumo?.totalSeguidores ?? 0 })}
            </span>
          </div>
        </CardContent>
      </Card>

      {empresa.descricao || empresa.culturaInclusiva ? (
        <Card className="mt-4 shadow-card">
          <CardContent className="space-y-4 p-5 sm:p-6">
            {empresa.descricao ? (
              <div>
                <h2 className="text-lg font-bold">{t("perfil.perfilEmpresa.sobreAEmpresa")}</h2>
                <p className="mt-2 whitespace-pre-wrap text-muted-foreground">{empresa.descricao}</p>
              </div>
            ) : null}
            {empresa.culturaInclusiva ? (
              <div>
                <h2 className="text-lg font-bold">{t("perfil.perfilEmpresa.culturaDeInclusao")}</h2>
                <p className="mt-2 whitespace-pre-wrap text-muted-foreground">{empresa.culturaInclusiva}</p>
              </div>
            ) : null}
          </CardContent>
        </Card>
      ) : null}

      <Card className="mt-4 shadow-card">
        <CardContent className="p-5 sm:p-6">
          <h2 className="text-lg font-bold">{t("perfil.perfilEmpresa.vagasPublicadas")}</h2>
          {carregandoVagas ? (
            <div role="status" aria-live="polite" className="flex items-center gap-2 py-4 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" aria-hidden="true" /> {t("dashboard.minhasVagas.carregandoVagas")}
            </div>
          ) : !vagas || vagas.length === 0 ? (
            <p className="mt-2 text-sm text-muted-foreground">{t("perfil.perfilEmpresa.nenhumaVagaPublicadaAinda")}</p>
          ) : (
            <ul className="mt-3 divide-y">
              {vagas.map((vaga) => (
                <li key={vaga.id} className="flex items-center justify-between gap-3 py-3">
                  <div className="min-w-0">
                    <Link
                      to="/vaga/$vagaId"
                      params={{ vagaId: vaga.id }}
                      className="font-semibold hover:underline focus-visible:underline"
                    >
                      {vaga.titulo}
                    </Link>
                    <p className="text-sm text-muted-foreground">
                      {vaga.cidade ?? t("perfil.perfilEmpresa.localNaoInformado")} · {t(`vaga.modalidade.${vaga.modalidade}` as ChaveBase)}
                    </p>
                  </div>
                  <Badge variant={vaga.status === "aberta" ? "default" : "secondary"} className="shrink-0 font-medium">
                    {rotuloDoValor(vaga.status)}
                  </Badge>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>

      {/* Fora de "Meu Perfil": as publicações continuam no feed e nada é apagado. Ao ver o perfil de outra
          empresa, a linha do tempo dela segue aqui. */}
      {!proprioPerfil && (
        <Card className="mt-4 shadow-card">
          <CardContent className="p-5 sm:p-6">
            {/* Uma única linha do tempo, com publicações e compartilhamentos intercalados por
                data. */}
            <h2 className="mb-4 text-lg font-bold">{t("perfil.perfilEmpresa.publicacoes")}</h2>
            <LinhaDoTempoUsuario usuarioId={empresa.usuarioId ?? ""} />
          </CardContent>
        </Card>
      )}
    </EstruturaApp>
  );
}
