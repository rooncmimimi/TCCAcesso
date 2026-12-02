import { LinkAutor } from "@/components/perfil/LinkAutor";
import { dividirComMencoes } from "@/lib/mencoes";
import type { Mencao } from "@/types";

/**
 * Texto de uma publicação ou comentário em que cada "@Nome" marcado é um link verde para o perfil.
 * Sem marcações (ou com o texto traduzido, em que o nome pode ter mudado), mostra o texto como veio.
 */
export function TextoComMencoes({ texto, mencoes }: { texto: string; mencoes?: Mencao[] | null }) {
  const trechos = dividirComMencoes(texto, mencoes);

  return (
    <>
      {trechos.map((trecho, i) =>
        trecho.usuarioId ? (
          <LinkAutor
            key={`${trecho.usuarioId}-${i}`}
            autorId={trecho.usuarioId}
            className="font-semibold text-primary hover:underline focus-visible:underline"
          >
            {trecho.texto}
          </LinkAutor>
        ) : (
          <span key={i}>{trecho.texto}</span>
        ),
      )}
    </>
  );
}

export default TextoComMencoes;
