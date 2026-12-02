import type { Mencao } from "@/types";

/** Quantos perfis uma publicação ou um comentário pode marcar (o servidor aplica o mesmo limite). */
export const MAX_MENCOES = 10;

const LETRA_OU_NUMERO = /[\p{L}\p{N}]/u;

/**
 * O "@abc" que a pessoa está digitando, olhando só o texto até o cursor: o "@" tem de abrir a palavra
 * (começo do texto ou depois de espaço, quebra de linha ou "("), e nomes têm espaço ("Grupo Carrefour
 * Brasil"), então o termo vai até 60 caracteres, sem outro "@" nem quebra de linha. Devolve a posição
 * do "@" e o termo sem ele, ou `null` quando não há marcação sendo digitada.
 *
 * `mencoes`: o que já foi marcado. Um "@Nome" completo já escolhido não é uma busca nova: sem isso a
 * lista reabriria logo depois de escolher (o espaço que a escolha deixa faz o nome parecer termo).
 */
export function mencaoEmDigitacao(
  texto: string,
  cursor: number,
  mencoes: Mencao[] = [],
): { inicio: number; termo: string } | null {
  const antes = texto.slice(0, cursor);
  const achado = /(?:^|[\s(])@([^@\n]{0,60})$/.exec(antes);
  if (!achado) return null;
  const termo = achado[1];
  // "@ " (arroba solta seguida de espaço) é só um arroba, não uma busca.
  if (termo.startsWith(" ")) return null;
  if (mencoes.some((m) => termo.startsWith(`${m.nome} `) || termo === m.nome)) return null;
  return { inicio: cursor - termo.length - 1, termo };
}

/** Troca o "@abc" digitado por "@Nome " e diz onde fica o cursor depois. */
export function inserirMencao(
  texto: string,
  inicio: number,
  cursor: number,
  nome: string,
): { texto: string; cursor: number } {
  const inserido = `@${nome} `;
  const proximo = texto.slice(0, inicio) + inserido + texto.slice(cursor).replace(/^ /, "");
  return { texto: proximo, cursor: inicio + inserido.length };
}

/** Só as marcações cujo "@Nome" continua no texto: quem apagou o nome perde o link. */
export function mencoesPresentes(texto: string, mencoes: Mencao[]): Mencao[] {
  return mencoes.filter((m) => texto.includes(`@${m.nome}`));
}

/** Acrescenta (ou troca) a marcação do mesmo perfil, respeitando o limite. */
export function adicionarMencao(mencoes: Mencao[], nova: Mencao): Mencao[] {
  const semRepetida = mencoes.filter((m) => m.usuarioId !== nova.usuarioId);
  return [...semRepetida, nova].slice(-MAX_MENCOES);
}

export type Trecho = { texto: string; usuarioId?: undefined } | { texto: string; usuarioId: string };

/**
 * Divide o texto em trechos comuns e trechos que são marcações. "@Nome" só vira link quando está na
 * lista (a lista é conferida pelo servidor) e é uma palavra inteira: "@Ana" não pega o começo de
 * "@Ananias" nem o fim de "email@Ana.com".
 */
export function dividirComMencoes(texto: string, mencoes: Mencao[] | undefined | null): Trecho[] {
  if (!mencoes || mencoes.length === 0 || !texto) return [{ texto }];

  const achados: { inicio: number; fim: number; usuarioId: string }[] = [];
  // Nomes mais longos primeiro: "@Grupo Carrefour Brasil" ganha de "@Grupo Carrefour".
  const ordenadas = [...mencoes].sort((a, b) => b.nome.length - a.nome.length);

  for (const mencao of ordenadas) {
    const marca = `@${mencao.nome}`;
    let de = 0;
    for (;;) {
      const inicio = texto.indexOf(marca, de);
      if (inicio === -1) break;
      const fim = inicio + marca.length;
      de = fim;
      const antes = inicio > 0 ? texto[inicio - 1] : "";
      const depois = fim < texto.length ? texto[fim] : "";
      if ((antes && LETRA_OU_NUMERO.test(antes)) || (depois && LETRA_OU_NUMERO.test(depois))) continue;
      if (achados.some((a) => inicio < a.fim && fim > a.inicio)) continue;
      achados.push({ inicio, fim, usuarioId: mencao.usuarioId });
    }
  }

  if (achados.length === 0) return [{ texto }];
  achados.sort((a, b) => a.inicio - b.inicio);

  const trechos: Trecho[] = [];
  let cursor = 0;
  for (const a of achados) {
    if (a.inicio > cursor) trechos.push({ texto: texto.slice(cursor, a.inicio) });
    trechos.push({ texto: texto.slice(a.inicio, a.fim), usuarioId: a.usuarioId });
    cursor = a.fim;
  }
  if (cursor < texto.length) trechos.push({ texto: texto.slice(cursor) });
  return trechos;
}
