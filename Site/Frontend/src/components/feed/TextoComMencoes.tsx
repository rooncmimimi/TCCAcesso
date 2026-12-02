import { Link } from "@tanstack/react-router";

import { LinkAutor } from "@/components/perfil/LinkAutor";
import { dividirComHashtags } from "@/lib/hashtags";
import { dividirComMencoes } from "@/lib/mencoes";
import type { Mencao } from "@/types";

const CLASSE_DO_LINK = "font-semibold text-primary hover:underline focus-visible:underline";

/**
 * Texto de uma publicação ou comentário com links: cada "@Nome" marcado leva ao perfil e cada "#tag"
 * leva às publicações com aquela hashtag, os dois em verde. Sem marcações (ou com o texto traduzido,
 * em que o nome pode ter mudado), os "@" ficam como texto e só as hashtags viram link.
 */
export function TextoComMencoes({ texto, mencoes }: { texto: string; mencoes?: Mencao[] | null }) {
  return (
    <>
      {dividirComMencoes(texto, mencoes).map((trecho, i) =>
        trecho.usuarioId ? (
          <LinkAutor key={`${trecho.usuarioId}-${i}`} autorId={trecho.usuarioId} className={CLASSE_DO_LINK}>
            {trecho.texto}
          </LinkAutor>
        ) : (
          <span key={i}>
            {dividirComHashtags(trecho.texto).map((parte, j) =>
              parte.tag ? (
                <Link key={j} to="/hashtag/$tag" params={{ tag: parte.tag }} className={CLASSE_DO_LINK}>
                  {parte.texto}
                </Link>
              ) : (
                parte.texto
              ),
            )}
          </span>
        ),
      )}
    </>
  );
}

export default TextoComMencoes;
